package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.utils.SecurityUtils;

import java.lang.reflect.Proxy;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** 内存Mapper替身验证归属与单条删除边界，不连接MySQL/Redis/MQ。 */
class CommentDeletionTest {
    private final Map<Long, Comment> records = new LinkedHashMap<>();
    private final CommentServiceImpl service = new CommentServiceImpl();
    private Long currentUserId = 3L;
    private int reads;
    private int writes;
    private boolean concurrentDeletion;

    @BeforeEach
    void setup() {
        // 100楼：101回复100，102回复101，103回复102。
        addComment(100L, 3L, null, null);
        addComment(101L, 3L, 100L, 100L);
        addComment(102L, 4L, 100L, 101L);
        addComment(103L, 5L, 100L, 102L);

        SecurityUtils security = new SecurityUtils() {
            @Override
            public Long getCurrentUserId() {
                return currentUserId;
            }
        };
        CommentMapper mapper = (CommentMapper) Proxy.newProxyInstance(
                CommentMapper.class.getClassLoader(),
                new Class<?>[]{CommentMapper.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("selectById")) {
                        reads++;
                        Comment comment = records.get(args[0]);
                        return comment != null && Integer.valueOf(0).equals(comment.getIsDeleted())
                                ? comment : null;
                    }
                    if (method.getName().equals("update")) {
                        writes++;
                        assertNull(args[0]);
                        @SuppressWarnings("unchecked")
                        UpdateWrapper<Comment> update = (UpdateWrapper<Comment>) args[1];
                        String where = update.getSqlSegment();
                        Map<String, Object> values = update.getParamNameValuePairs();
                        Long id = ((Number) boundValue(where, "id", values)).longValue();
                        // 更新本身也必须约束文章评论、当前用户和未删除状态。
                        assertEquals(1, boundValue(where, "type", values));
                        assertEquals(currentUserId, boundValue(where, "comment_user_id", values));
                        assertEquals(0, boundValue(where, "is_deleted", values));
                        assertFalse(where.contains("parent_id"), "不可按整个楼层删除");

                        if (concurrentDeletion) {
                            return 0;
                        }
                        Comment comment = records.get(id);
                        if (comment == null || !currentUserId.equals(comment.getCommentUserId())
                                || !Integer.valueOf(1).equals(comment.getType())
                                || !Integer.valueOf(0).equals(comment.getIsDeleted())) {
                            return 0;
                        }
                        String assignments = update.getSqlSet();
                        comment.setIsDeleted((Integer) boundValue(assignments, "is_deleted", values));
                        comment.setUpdateTime((Date) boundValue(assignments, "update_time", values));
                        return 1;
                    }
                    throw new AssertionError("Unexpected mapper operation: " + method.getName());
                });
        ArticleMapper articles = (ArticleMapper) Proxy.newProxyInstance(
                ArticleMapper.class.getClassLoader(), new Class<?>[]{ArticleMapper.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("selectOne")) {
                        Article article = new Article();
                        article.setId(10L);
                        article.setStatus(1);
                        return article;
                    }
                    throw new AssertionError("Unexpected article operation: " + method.getName());
                });
        ReflectionTestUtils.setField(service, "securityUtils", security);
        ReflectionTestUtils.setField(service, "commentMapper", mapper);
        ReflectionTestUtils.setField(service, "articleMapper", articles);
    }

    @Test
    void anonymousCannotDeleteOrReadTheTarget() {
        currentUserId = null;
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(101L));
        assertEquals(0, reads);
        assertEquals(0, writes);
    }

    @Test
    void invalidIdsAreRejectedBeforeMapperAccess() {
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(null));
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(0L));
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(-1L));
        assertEquals(0, reads);
        assertEquals(0, writes);
    }

    @Test
    void owningTheRootDoesNotGrantDeletionOfOthersReplies() {
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(102L));
        assertEquals(0, writes);
        assertEquals(0, records.get(102L).getIsDeleted());
    }

    @Test
    void missingDeletedAndNonArticleCommentsAreRejected() {
        records.get(101L).setType(2);
        records.get(100L).setIsDeleted(1);
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(999L));
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(100L));
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(101L));
        assertEquals(0, writes);
    }

    @Test
    void deletingMiddleReplyKeepsOthersAndTheirReplyRelationships() {
        records.get(101L).setIsCheck(0); // 待审核评论也允许本人删除。
        assertEquals(200, service.deleteOwnComment(101L).getCode());
        assertEquals(1, records.get(101L).getIsDeleted());
        assertNotNull(records.get(101L).getUpdateTime());
        assertEquals(0, records.get(100L).getIsDeleted());
        assertEquals(0, records.get(102L).getIsDeleted());
        assertEquals(0, records.get(103L).getIsDeleted());
        assertEquals(101L, records.get(102L).getReplyId());
        assertEquals(102L, records.get(103L).getReplyId());
        assertEquals(100L, records.get(102L).getParentId());
        assertEquals(1, writes);
    }

    @Test
    void deletingRootKeepsRepliesButPublicReplyEntryRejectsTheFloor() {
        assertEquals(200, service.deleteOwnComment(100L).getCode());
        assertEquals(0, records.get(101L).getIsDeleted());
        assertEquals(0, records.get(102L).getIsDeleted());
        assertThrows(BusinessException.class,
                () -> service.listReplyComment(10L, 100L, 1, 10));
        assertEquals(1, writes);
    }

    @Test
    void repeatedDeletionIsRejectedWithoutAnotherUpdate() {
        service.deleteOwnComment(101L);
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(101L));
        assertEquals(1, writes);
    }

    @Test
    void zeroAffectedRowsReportsConcurrentChange() {
        concurrentDeletion = true;
        assertThrows(BusinessException.class, () -> service.deleteOwnComment(101L));
        assertEquals(0, records.get(101L).getIsDeleted());
    }

    private void addComment(Long id, Long userId, Long parentId, Long replyId) {
        Comment comment = new Comment();
        comment.setId(id);
        comment.setType(1);
        comment.setTypeId(10L);
        comment.setCommentUserId(userId);
        comment.setParentId(parentId);
        comment.setReplyId(replyId);
        comment.setIsDeleted(0);
        comment.setIsCheck(1);
        records.put(id, comment);
    }

    private Object boundValue(String sql, String column, Map<String, Object> values) {
        Pattern pattern = Pattern.compile("\\b" + column
                + "\\s*=\\s*#\\{ew\\.paramNameValuePairs\\.(\\w+)\\}");
        Matcher matcher = pattern.matcher(sql);
        assertTrue(matcher.find(), "缺少必要字段约束或赋值：" + column);
        return values.get(matcher.group(1));
    }
}
