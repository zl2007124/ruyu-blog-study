package xyz.kuailemao.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import xyz.kuailemao.domain.DTO.TagDTO;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.ArticleTag;
import xyz.kuailemao.domain.entity.Tag;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.ArticleTagMapper;
import xyz.kuailemao.mapper.TagMapper;
import xyz.kuailemao.utils.RedisCache;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

/** 可选的真实MySQL验收，测试新增的数据全部随事务回滚。 */
@EnabledIfEnvironmentVariable(named = "BLOG_DB_TESTS", matches = "true")
@ActiveProfiles("dev")
@SpringBootTest(properties = {"spring.quartz.auto-startup=false",
        "blog.comment-notice.retry-enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false", "spring.rabbitmq.listener.direct.auto-startup=false"})
@Transactional
class SupplementaryBusinessIntegrationTest {
    @Resource private TagService tagService;
    @Resource private ArticleBrowseService browseService;
    @Resource private TagMapper tagMapper;
    @Resource private ArticleMapper articleMapper;
    @Resource private ArticleTagMapper articleTagMapper;
    @Resource private JdbcTemplate jdbcTemplate;
    @MockBean private RedisCache redisCache;
    @MockBean private FileService fileService;

    @Test
    void tagCrudUsesTrimmedNamesAndLogicalDeletion() {
        String name = "test-" + UUID.randomUUID().toString().substring(0, 8);
        TagDTO dto = new TagDTO();
        dto.setTagName(" " + name + " ");
        tagService.add(dto);
        Tag tag = tagMapper.selectOne(new QueryWrapper<Tag>().eq("tag_name", name));
        assertNotNull(tag.getId());
        assertNotNull(tag.getUpdateTime());
        assertEquals(0L, tagService.getById(tag.getId()).getArticleCount());
        assertThrows(BusinessException.class, () -> tagService.add(dto));
        dto.setId(tag.getId());
        dto.setTagName(name + "-new");
        tagService.update(dto);
        assertEquals(name + "-new", tagService.getById(tag.getId()).getTagName());
        tagService.delete(List.of(tag.getId(), tag.getId()));
        assertNull(tagMapper.selectById(tag.getId()));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT is_deleted FROM t_tag WHERE id = ?",
                Integer.class, tag.getId()));
        assertThrows(BusinessException.class, () -> tagService.getById(tag.getId()));
    }

    @Test
    void publicCountsExcludePrivateArticlesAndAssociatedTagsCannotBeDeleted() {
        Tag tag = new Tag();
        tag.setTagName("test-" + UUID.randomUUID().toString().substring(0, 8));
        tag.setCreateTime(new Date());
        tag.setUpdateTime(new Date());
        tag.setIsDeleted(0);
        tagMapper.insert(tag);
        for (int status : new int[]{1, 2, 3}) {
            Article article = article(status);
            ArticleTag link = new ArticleTag();
            link.setArticleId(article.getId());
            link.setTagId(tag.getId());
            link.setCreateTime(new Date());
            link.setIsDeleted(0);
            articleTagMapper.insert(link);
        }
        assertEquals(1L, tagMapper.selectTagViews(tag.getId(), null, null, null, true).get(0).getArticleCount());
        assertEquals(3L, tagService.getById(tag.getId()).getArticleCount());
        assertThrows(BusinessException.class, () -> tagService.delete(List.of(tag.getId())));
        assertNotNull(tagMapper.selectById(tag.getId()));
    }

    @Test
    void publicQueriesExcludePrivateDraftAndDeletedArticles() {
        Article visible = article(1);
        Article privateArticle = article(2);
        Article draft = article(3);
        Article deleted = article(1);
        articleMapper.deleteById(deleted.getId());
        List<Long> hidden = List.of(privateArticle.getId(), draft.getId(), deleted.getId());
        assertTrue(browseService.hot(20).stream().anyMatch(vo -> visible.getId().equals(vo.getId())));
        assertTrue(browseService.recommend(20).stream().anyMatch(vo -> visible.getId().equals(vo.getId())));
        for (var vo : browseService.hot(20)) assertFalse(hidden.contains(vo.getId()));
        for (var vo : browseService.recommend(20)) assertFalse(hidden.contains(vo.getId()));
        for (var vo : browseService.random(20)) assertFalse(hidden.contains(vo.getId()));
        for (var vo : browseService.archive(1, 100, null, null).getRecords()) {
            assertFalse(hidden.contains(vo.getId()));
        }
        assertThrows(BusinessException.class, () -> browseService.related(1L, privateArticle.getId(), 5));
        for (var vo : browseService.related(1L, visible.getId(), 20)) {
            assertFalse(hidden.contains(vo.getId()));
            assertNotEquals(visible.getId(), vo.getId());
        }
        assertThrows(BusinessException.class, () -> browseService.hot(0));
        assertThrows(BusinessException.class, () -> browseService.random(21));
        assertThrows(BusinessException.class, () -> browseService.archive(1, 10, null, 1));
        assertThrows(BusinessException.class, () -> browseService.archive(1, 10, 2026, 13));
    }

    private Article article(int status) {
        Article article = new Article();
        article.setUserId(1L);
        article.setCategoryId(1L);
        article.setArticleTitle("test-" + UUID.randomUUID().toString().substring(0, 8));
        article.setArticleContent("事务回滚的测试文章");
        article.setArticleCover("");
        article.setArticleType(1);
        article.setStatus(status);
        article.setIsTop(1);
        article.setVisitCount(999999L);
        article.setCreateTime(new Date());
        article.setUpdateTime(new Date());
        article.setIsDeleted(0);
        articleMapper.insert(article);
        return article;
    }
}
