package xyz.kuailemao.service.impl;

import jakarta.annotation.Resource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import xyz.kuailemao.config.RabbitConfig;
import xyz.kuailemao.domain.DTO.CommentAddDTO;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.response.ResponseResult;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.service.CommentService;
import xyz.kuailemao.utils.SecurityUtils;
import java.util.Date;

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
        Comment comment = Comment.builder()
                .type(1)
                .typeId(articleId)
                .commentContent(commentAddDTO.getContent())
                .commentUserId(userId)
                .isCheck(1)
                .isDeleted(0)
                .updateTime(new Date())
                .createTime(new Date())
                .build();

       int count =  commentMapper.insert(comment);
       if (count == 0) {
           return ResponseResult.failure("评论失败");
       }
        Long commentId = comment.getId();
        String message = String.valueOf(commentId);

        rabbitTemplate.convertAndSend(
                RabbitConfig.COMMENT_QUEUE,
                message
        );
        return ResponseResult.success();
    }

    @Override
    public ResponseResult<?> listComment(Long articleId, Integer page, Integer pageSize) {
        // TODO: Day 12 实现
        throw new UnsupportedOperationException("TODO: Day 12 实现 listComment");
    }
}
