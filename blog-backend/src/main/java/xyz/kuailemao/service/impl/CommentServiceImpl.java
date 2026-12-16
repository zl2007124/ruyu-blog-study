package xyz.kuailemao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xyz.kuailemao.config.RabbitConfig;
import xyz.kuailemao.domain.DTO.CommentAddDTO;
import xyz.kuailemao.domain.DTO.CommentAuditDTO;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.domain.vo.CommentListVO;
import xyz.kuailemao.exceptions.BusinessException;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.CommentService;
import xyz.kuailemao.utils.SecurityUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 评论服务实现（Day 12 实现）。
 *
 * 异步邮件思路：
 * 1. 评论入库
 * 2. 用 RabbitTemplate.convertAndSend() 把"评论信息"投递到邮件队列
 * 3. 消费者（EmailQueueListener）收到消息后发邮件通知作者
 * 这样发邮件（慢操作）不阻塞评论接口（快操作），实现解耦。
 */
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
                if(user.getAvatar() != null) {
                    vo.setAvatar(user.getAvatar());
                }
            }
            voList.add(vo);
        }
        resultPage.setRecords(voList);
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
        return ResponseResult.success();
    }
}
