package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import xyz.kuailemao.config.RabbitConfig;
import xyz.kuailemao.domain.DTO.CommentAddDTO;
import xyz.kuailemao.domain.DTO.CommentAuditDTO;
import xyz.kuailemao.domain.DTO.CommentQueryDTO;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.entity.CommentNotice;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.CommentBackVO;
import xyz.kuailemao.domain.vo.CommentListVO;
import xyz.kuailemao.domain.vo.CommentReplyVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.mapper.CommentNoticeMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.CommentService;
import xyz.kuailemao.service.FileService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.*;

/**
 * 评论服务实现（Day 12 实现）。
 *
 * 异步邮件思路：
 * 1. 评论入库
 * 2. 用 RabbitTemplate.convertAndSend() 把"评论信息"投递到邮件队列
 * 3. 消费者（EmailQueueListener）收到消息后发邮件通知作者
 * 这样发邮件（慢操作）不阻塞评论接口（快操作），实现解耦。
 */
@Slf4j
@Service
public class CommentServiceImpl implements CommentService {

    @Resource
    private SecurityUtils securityUtils;
    @Resource
    private ArticleMapper articleMapper;
    @Resource
    private CommentMapper commentMapper;
    @Resource
    private RabbitTemplate rabbitTemplate;
    @Resource
    private UserMapper userMapper;
    @Resource
    private FileService fileService;
    @Resource
    private CommentNoticeMapper commentNoticeMapper;

    private void checkCommentCanBeApproved(Comment comment) {
        if (!Integer.valueOf(1).equals(comment.getType())
                || comment.getTypeId() == null) {
            throw new BusinessException("不是有效的文章评论");
        }

        Long articleId = comment.getTypeId();
        Article article = articleMapper.selectById(articleId);

        if (article == null
                || !Integer.valueOf(1).equals(article.getStatus())) {
            throw new BusinessException("文章不存在或不是公开状态");
        }

        // 顶级评论没有父评论，也没有直接回复对象
        if (comment.getParentId() == null) {
            if (comment.getReplyId() != null
                    || comment.getReplyUserId() != null) {
                throw new BusinessException("顶级评论的回复关系异常");
            }
            return;
        }

        // 楼内回复必须明确回复了哪条评论、哪个用户
        if (comment.getReplyId() == null
                || comment.getReplyUserId() == null) {
            throw new BusinessException("回复关系不完整");
        }

        Comment parentComment = commentMapper.selectById(
                comment.getParentId()
        );

        if (parentComment == null
                || !Integer.valueOf(1).equals(parentComment.getType())
                || !articleId.equals(parentComment.getTypeId())
                || !Integer.valueOf(1).equals(parentComment.getIsCheck())
                || parentComment.getParentId() != null) {
            throw new BusinessException("所属顶级评论不存在或未审核通过");
        }

        Comment replyComment = commentMapper.selectById(
                comment.getReplyId()
        );

        if (replyComment == null
                || !Integer.valueOf(1).equals(replyComment.getType())
                || !articleId.equals(replyComment.getTypeId())
                || !Integer.valueOf(1).equals(replyComment.getIsCheck())) {
            throw new BusinessException("被回复评论不存在或未审核通过");
        }

        // 确定直接回复目标属于哪个楼层
        Long targetParentId = replyComment.getParentId();
        if (targetParentId == null) {
            targetParentId = replyComment.getId();
        }

        if (!comment.getParentId().equals(targetParentId)) {
            throw new BusinessException("被回复评论不属于当前楼层");
        }

        if (!comment.getReplyUserId().equals(
                replyComment.getCommentUserId())) {
            throw new BusinessException("被回复用户与目标评论不匹配");
        }
    }

    /**
     * 按后台筛选条件查询评论分页。
     * dto 的参数校验由后续接口入口完成。
     */
    private Page<Comment> queryBackCommentPage(CommentQueryDTO dto) {
        QueryWrapper<Comment> condition = new QueryWrapper<>();

        // 本课只管理文章评论
        condition.eq("type", 1);

        Long articleId = dto.getArticleId();
        if (articleId != null) {
            condition.eq("type_id", articleId);
        }

        Integer isCheck = dto.getIsCheck();
        if (isCheck != null) {
            condition.eq("is_check", isCheck);
        }

        String keyword = dto.getKeyword();
        if (keyword != null) {
            keyword = keyword.trim();

            if (!keyword.isEmpty()) {
                condition.like("comment_content", keyword);
            }
        }

        condition.orderByDesc("create_time");
        condition.orderByDesc("id");

        Page<Comment> commentPage = new Page<>(
                dto.getPage(),
                dto.getPageSize()
        );

        return commentMapper.selectPage(commentPage, condition);
    }
    /**
     * 仅在事务内调用：事务提交成功后投递评论通知。
     */
    private void sendCommentNoticeAfterCommit(Long noticeId) {
        TransactionSynchronization callback =
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        String message = String.valueOf(noticeId);

                        try {
                            rabbitTemplate.convertAndSend(
                                    RabbitConfig.COMMENT_QUEUE,
                                    message
                            );
                        } catch (AmqpException e) {
                            log.error(
                                    "通知任务{}投递失败，异常类型为{}",
                                    noticeId,
                                    e.getClass().getSimpleName()
                            );
                        }
                    }
                };

        TransactionSynchronizationManager.registerSynchronization(
                callback
        );
    }
    private User getCommentDisplayUser(
            Long userId,
            Map<Long, User> userCache) {

        if (userId == null) {
            return null;
        }

        if (userCache.containsKey(userId)) {
            return userCache.get(userId);
        }

        QueryWrapper<User> condition = new QueryWrapper<>();
        condition.select("id", "nickname", "avatar");
        condition.eq("id", userId);
        condition.eq("is_deleted", 0);

        User user = userMapper.selectOne(condition);

        userCache.put(userId, user);
        return user;
    }
    private String getCommentNickname(Long userId, Map<Long, String> nicknameCache) {

        if (userId == null) {
            return "用户已注销";
        }

        if (nicknameCache.containsKey(userId)) {
            return nicknameCache.get(userId);
        }

        QueryWrapper<User> condition = new QueryWrapper<>();
        condition.select("id", "nickname");
        condition.eq("id", userId);
        condition.eq("is_deleted", 0);

        User user = userMapper.selectOne(condition);

        String nickname = "用户已注销";
        if (user != null) {
            nickname = user.getNickname();

            if (nickname == null || nickname.isBlank()) {
                nickname = "用户";
            }
        }

        nicknameCache.put(userId, nickname);
        return nickname;
    }
    private Page<CommentReplyVO> convertReplyCommentPage(
            Page<Comment> commentPage) {

        Page<CommentReplyVO> resultPage = new Page<>(
                commentPage.getCurrent(),
                commentPage.getSize(),
                commentPage.getTotal()
        );

        Map<Long, User> userCache = new HashMap<>();
        List<CommentReplyVO> voList = new ArrayList<>();

        for (Comment comment : commentPage.getRecords()) {
            CommentReplyVO vo = new CommentReplyVO();

            vo.setId(comment.getId());
            vo.setArticleId(comment.getTypeId());
            vo.setParentId(comment.getParentId());
            vo.setReplyId(comment.getReplyId());
            vo.setCommentUserId(comment.getCommentUserId());
            vo.setReplyUserId(comment.getReplyUserId());
            vo.setCommentContent(comment.getCommentContent());
            vo.setCreateTime(comment.getCreateTime());

            vo.setNickname("用户已注销");
            vo.setAvatar("");

            User user = getCommentDisplayUser(
                    comment.getCommentUserId(),
                    userCache
            );

            if (user != null) {
                String nickname = user.getNickname();
                if (nickname == null || nickname.isBlank()) {
                    nickname = "用户";
                }
                vo.setNickname(nickname);

                String avatar = user.getAvatar();
                if (avatar != null && !avatar.isBlank()) {
                    if (!avatar.startsWith("http://")
                            && !avatar.startsWith("https://")) {
                        avatar = fileService.createPreviewUrl(avatar);
                    }
                    vo.setAvatar(avatar);
                }
            }

            vo.setReplyNickname("");

            if (comment.getReplyUserId() != null) {
                String replyNickname = "用户已注销";

                User replyUser = getCommentDisplayUser(
                        comment.getReplyUserId(),
                        userCache
                );

                if (replyUser != null) {
                    replyNickname = replyUser.getNickname();

                    if (replyNickname == null || replyNickname.isBlank()) {
                        replyNickname = "用户";
                    }
                }

                vo.setReplyNickname(replyNickname);
            }

            voList.add(vo);
        }

        resultPage.setRecords(voList);
        return resultPage;
    }
    private Page<Comment> queryReplyCommentPage(
            Long articleId,
            Long parentId,
            Integer page,
            Integer pageSize) {

        if (articleId == null || articleId <= 0) {
            throw new BusinessException("文章编号参数错误");
        }

        if (parentId == null || parentId <= 0) {
            throw new BusinessException("顶级评论编号参数错误");
        }

        if (page == null || page < 1) {
            throw new BusinessException("页码必须大于等于1");
        }

        if (pageSize == null || pageSize < 1 || pageSize > 100) {
            throw new BusinessException("每页数量必须在1到100之间");
        }

        // 只检查文章是否公开，不需要查询正文
        QueryWrapper<Article> articleCondition = new QueryWrapper<>();
        articleCondition.select("id", "status");
        articleCondition.eq("id", articleId);

        Article article = articleMapper.selectOne(articleCondition);

        if (article == null
                || !Integer.valueOf(1).equals(article.getStatus())) {
            throw new BusinessException("文章不存在或不是公开状态");
        }

        Comment parentComment = commentMapper.selectById(parentId);

        if (parentComment == null
                || !Integer.valueOf(1).equals(parentComment.getType())
                || !articleId.equals(parentComment.getTypeId())
                || !Integer.valueOf(1).equals(parentComment.getIsCheck())
                || parentComment.getParentId() != null) {
            throw new BusinessException("顶级评论不存在或不可查看");
        }

        QueryWrapper<Comment> condition = new QueryWrapper<>();
        condition.eq("type", 1);
        condition.eq("type_id", articleId);
        condition.eq("parent_id", parentId);
        condition.eq("is_check", 1);
        condition.orderByAsc("create_time");
        condition.orderByAsc("id");

        Page<Comment> commentPage = new Page<>(page, pageSize);

        return commentMapper.selectPage(commentPage, condition);
    }
    /**
     * 创建评论通知任务
     */
    private Long createCommentNotice(Long commentId) {

        CommentNotice notice = new CommentNotice();

        notice.setCommentId(commentId);
        notice.setStatus(0);
        notice.setRetryCount(0);

        // 两分钟后允许进行补偿
        long nextTime = System.currentTimeMillis() + 2 * 60 * 1000;

        notice.setNextRetryTime(new Date(nextTime));

        int rows = commentNoticeMapper.insert(notice);

        if (rows != 1 || notice.getId() == null) {
            throw new BusinessException("创建评论通知任务失败");
        }

        return notice.getId();
    }
    /**
     * 将Comment对象转换为CommentBackVO对象
     */
    private Page<CommentBackVO> convertBackCommentPage(Page<Comment> commentPage) {

        Page<CommentBackVO> resultPage = new Page<>(
                commentPage.getCurrent(),
                commentPage.getSize(),
                commentPage.getTotal()
        );

        Map<Long, String> articleTitles = new HashMap<>();
        Map<Long, String> nicknameCache = new HashMap<>();
        List<CommentBackVO> voList = new ArrayList<>();

        for (Comment comment : commentPage.getRecords()) {
            CommentBackVO vo = new CommentBackVO();

            vo.setId(comment.getId());
            vo.setArticleId(comment.getTypeId());
            vo.setParentId(comment.getParentId());
            vo.setReplyId(comment.getReplyId());
            vo.setCommentUserId(comment.getCommentUserId());
            vo.setReplyUserId(comment.getReplyUserId());
            vo.setCommentContent(comment.getCommentContent());
            vo.setIsCheck(comment.getIsCheck());
            vo.setCreateTime(comment.getCreateTime());
            vo.setUpdateTime(comment.getUpdateTime());

            Long articleId = comment.getTypeId();
            String articleTitle = "文章已删除";

            if (articleId != null) {
                if (!articleTitles.containsKey(articleId)) {
                    QueryWrapper<Article> condition = new QueryWrapper<>();
                    condition.select("id", "article_title");
                    condition.eq("id", articleId);

                    Article article = articleMapper.selectOne(condition);

                    if (article != null) {
                        articleTitle = article.getArticleTitle();

                        if (articleTitle == null || articleTitle.isBlank()) {
                            articleTitle = "未命名文章";
                        }
                    }

                    articleTitles.put(articleId, articleTitle);
                }

                articleTitle = articleTitles.get(articleId);
            }

            vo.setArticleTitle(articleTitle);

            String nickname = getCommentNickname(
                    comment.getCommentUserId(),
                    nicknameCache
            );
            vo.setNickname(nickname);

            // 顶级评论没有被回复人
            vo.setReplyNickname("");

            if (comment.getReplyUserId() != null) {
                String replyNickname = getCommentNickname(
                        comment.getReplyUserId(),
                        nicknameCache
                );
                vo.setReplyNickname(replyNickname);
            }

            voList.add(vo);
        }

        resultPage.setRecords(voList);
        return resultPage;
    }
    @Override
    public ResponseResult<Void> addComment(CommentAddDTO commentAddDTO) {
       //检查用户是否登录
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            return ResponseResult.failure("用户未登录");
        }

        Long articleId = commentAddDTO.getArticleId();
        if (articleId == null) {
            return ResponseResult.failure("文章编号参数错误");
        }
        Article article = articleMapper.selectById(articleId);
        if (article == null
                || article.getStatus() == null
                || article.getStatus() != 1) {
            return ResponseResult.failure("文章不存在或不是公开状态");
        }
        Long replyId = commentAddDTO.getReplyId();

        Long parentId = null;
        Long replyUserId = null;

        if(replyId != null)
        {
            if(replyId<=0)
            {
                return ResponseResult.failure("评论编号参数错误");
            }


        Comment replyComment = commentMapper.selectById(replyId);

        if(replyComment==null
                ||!Integer.valueOf(1).equals(replyComment.getIsCheck())
                ||!articleId.equals(replyComment.getTypeId())
                ||!Integer.valueOf(1).equals(replyComment.getType())
        )
            return ResponseResult.failure("评论不存在或不是公开状态或不是对当前文章的评论");

        Comment parentComment = replyComment;

        if(replyComment.getParentId() !=null) {
            parentComment = commentMapper.selectById(
                replyComment.getParentId()
            );
        }

        if (parentComment == null
                    || !Integer.valueOf(1).equals(parentComment.getType())
                    || !articleId.equals(parentComment.getTypeId())
                    || !Integer.valueOf(1).equals(parentComment.getIsCheck())
                    || parentComment.getParentId() != null) {
                return ResponseResult.failure("所属顶级评论不存在或不可回复");
        }

        if (replyComment.getCommentUserId() == null) {
                return ResponseResult.failure("被回复评论数据异常");
        }

        parentId = parentComment.getId();
        replyUserId = replyComment.getCommentUserId();
    }
        Comment comment = Comment.builder()
                .type(1)
                .typeId(articleId)
                .parentId(parentId)
                .replyId(replyId)
                .replyUserId(replyUserId)
                .commentContent(commentAddDTO.getContent())
                .commentUserId(userId)
                .isCheck(0)
                .isDeleted(0)
                .updateTime(new Date())
                .createTime(new Date())
                .build();

       int count =  commentMapper.insert(comment);
       if (count == 0) {
           return ResponseResult.failure("评论失败");
       }
     /*   Long commentId = comment.getId();
        String message = String.valueOf(commentId);

        rabbitTemplate.convertAndSend(
                RabbitConfig.COMMENT_QUEUE,
                message
        );*/
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<?> listComment(Long articleId, Integer page, Integer pageSize) {
      //分页查询
        if (articleId == null || articleId <= 0) {
            return ResponseResult.failure("文章编号参数错误");
        }
        if (page == null || page < 1) {
            return ResponseResult.failure("页码参数错误");
        }

        if (pageSize == null || pageSize < 1 || pageSize > 100) {
            return ResponseResult.failure("每页数量必须在1到100之间");
        }
        Article article = articleMapper.selectById(articleId);
        if (article == null
                || article.getStatus() == null
                || article.getStatus() != 1) {
            return ResponseResult.failure("文章不存在或不是公开状态");
        }
        Page<Comment> commentPage = new Page<>(page, pageSize);
        QueryWrapper<Comment> condition = new QueryWrapper<>();
        condition.eq("type", 1)
                .eq("type_id", articleId)
                .eq("is_deleted", 0)
                .eq("is_check", 1)
                .isNull("parent_id")
                .orderByDesc("create_time")
                .orderByDesc("id");

        commentPage = commentMapper.selectPage(commentPage, condition);
        Page<CommentListVO> resultPage = new Page<>(
                commentPage.getCurrent(),
                commentPage.getSize(),
                commentPage.getTotal()
        );
        List<CommentListVO> voList = new ArrayList<>();
        for(Comment comment : commentPage.getRecords())
        {
            CommentListVO vo = CommentListVO.builder()
                    .id(comment.getId())
                    .articleId(comment.getTypeId())
                    .commentContent(comment.getCommentContent())
                    .createTime(comment.getCreateTime())
                    .build();
            vo.setNickname("用户已注销");
            vo.setAvatar("");
            User user = userMapper.selectById(comment.getCommentUserId());
            if (user != null &&Integer.valueOf(0).equals(user.getIsDeleted())) {

                String nickname = user.getNickname();
                if (nickname == null || nickname.isBlank()) {
                    nickname = "用户";
                }
                vo.setNickname(nickname);
                String avatar = user.getAvatar();
                if (avatar != null && !avatar.isBlank()) {
                    if (!avatar.startsWith("http://")
                            && !avatar.startsWith("https://")) {
                        avatar = fileService.createPreviewUrl(avatar);
                    }
                    vo.setAvatar(avatar);
                }
            }
            voList.add(vo);
        }
        resultPage.setRecords(voList);
        return ResponseResult.success(resultPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<Void> deleteOwnComment(Long id) {
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("请先登录");
        }
        if (id == null || id <= 0) {
            throw new BusinessException("评论编号参数错误");
        }

        Comment comment = commentMapper.selectById(id);
        if (comment == null
                || !Integer.valueOf(1).equals(comment.getType())
                || !userId.equals(comment.getCommentUserId())) {
            throw new BusinessException("评论不存在或无权删除");
        }

        // 只删除指定评论，保留其他人的回复及原有回复关系。
        UpdateWrapper<Comment> update = new UpdateWrapper<>();
        update.eq("id", id);
        update.eq("type", 1);
        update.eq("comment_user_id", userId);
        update.eq("is_deleted", 0);
        update.set("is_deleted", 1);
        update.set("update_time", new Date());

        int rows = commentMapper.update(null, update);
        if (rows != 1) {
            throw new BusinessException("评论状态已变化，请刷新后重试");
        }
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Page<CommentReplyVO>> listReplyComment(
            Long articleId,
            Long parentId,
            Integer page,
            Integer pageSize) {

        Page<Comment> commentPage = queryReplyCommentPage(
                articleId,
                parentId,
                page,
                pageSize
        );

        Page<CommentReplyVO> resultPage =
                convertReplyCommentPage(commentPage);

        return ResponseResult.success(resultPage);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<Void> auditComment(CommentAuditDTO dto) {
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("用户未登录");
        }
        if(dto==null||dto.getId()==null||dto.getId()<=0){
            throw new BusinessException("评论编号参数错误");
        }

        Integer targetStatus = dto.getIsCheck();
        if(!Integer.valueOf(0).equals(targetStatus)
                && !Integer.valueOf(1).equals(targetStatus))   {
            throw new BusinessException("审核状态参数错误");
        }

        Comment comment = commentMapper.selectById(dto.getId());
        if(comment==null||!Integer.valueOf(1).equals(comment.getType())) {
            throw new BusinessException("评论不存在");
        }

        Integer oldStatus = comment.getIsCheck();
        if(!Integer.valueOf(0).equals(oldStatus)&& !Integer.valueOf(1).equals(oldStatus)){
            throw new BusinessException("评论审核状态异常");
        }
        if (targetStatus.equals(oldStatus)) {
            return ResponseResult.success();
        }
        if (Integer.valueOf(1).equals(targetStatus)) {
            checkCommentCanBeApproved(comment);
        }
        UpdateWrapper<Comment> update = new UpdateWrapper<>();
        update.eq("id", comment.getId());
        update.eq("type", 1);
        update.eq("is_check", oldStatus);
        update.set("is_check", targetStatus);
        update.set("update_time", new Date());

        int rows = commentMapper.update(null, update);
        if (rows != 1) {
            throw new BusinessException("评论状态已变化，请刷新后重试");
        }
        if (Integer.valueOf(0).equals(oldStatus)
                && Integer.valueOf(1).equals(targetStatus)) {
            // 创建通知记录
            Long noticeId = createCommentNotice(comment.getId());

            sendCommentNoticeAfterCommit(noticeId);
        }
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<Page<CommentBackVO>> listBackComment(CommentQueryDTO dto) {
        Long userId = securityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("用户未登录");
        }
        if(dto == null)
        {
            throw new BusinessException("参数错误");
        }
        Page<Comment> commentPage = queryBackCommentPage(dto);

        Page<CommentBackVO> resultPage = convertBackCommentPage(commentPage);

        return ResponseResult.success(resultPage);

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ResponseResult<Void> deleteCommentAsAdmin(Long id) {
       Long userId = securityUtils.getCurrentUserId();
       if (userId == null) {
           throw new BusinessException("用户未登录");
       }
       if (id == null || id <= 0) {
           throw new BusinessException("评论编号参数错误");
       }
       Comment comment = commentMapper.selectById(id);
       if(comment==null||!Integer.valueOf(1).equals(comment.getType())){
           throw new BusinessException("评论不存在");
       }
       UpdateWrapper<Comment> update = new UpdateWrapper<>();
       update.eq("id", id);
       update.eq("type", 1);
       update.eq("is_deleted", 0);
       update.set("is_deleted", 1);
       update.set("update_time", new Date());

       int rows = commentMapper.update(null, update);
       if(rows != 1)
           throw new BusinessException("评论状态已变化，请刷新后重试");
       return ResponseResult.success();
    }
}
