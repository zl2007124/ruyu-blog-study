package xyz.kuailemao.listener;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import java.util.Locale;
import xyz.kuailemao.config.RabbitConfig;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.mapper.UserMapper;
import xyz.kuailemao.service.CommentService;
import xyz.kuailemao.service.MailService;

@Slf4j
@Component
public class CommentNoticeListener {

    @Resource
    private CommentMapper commentMapper;

    @Resource
    private ArticleMapper articleMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private MailService mailService;


    @RabbitListener(queues = RabbitConfig.COMMENT_QUEUE)
    public void receive(String commentId) {

       Long id = Long.valueOf(commentId);
       Comment comment = commentMapper.selectById(id);
       if(comment == null)
       {
           log.info("评论不存在：{}", commentId);
           return;
       }
       if(!Integer.valueOf(1).equals(comment.getType())||!Integer.valueOf(1).equals(comment.getIsCheck())) {
           return;
       }
           Article article = articleMapper.selectById(comment.getTypeId());
       if(article == null||!Integer.valueOf(1).equals(article.getStatus())) {
           log.info("文章不存在：{}", comment.getTypeId());
           return;
       }
       Long recipientId = article.getUserId();
       if(comment.getParentId() != null) {
           Comment parentComment = commentMapper.selectById(
                   comment.getParentId()
           );
           if (parentComment == null
                   || !Integer.valueOf(1).equals(parentComment.getType())
                   || !comment.getTypeId().equals(parentComment.getTypeId())
                   || !Integer.valueOf(1).equals(parentComment.getIsCheck())
                   || parentComment.getParentId() != null) {
               return;
           }

           if (comment.getReplyId() == null || comment.getReplyUserId() == null) {
               return;
           }
           //查询直接回复的评论
           Comment replyComment = commentMapper.selectById(
               comment.getReplyId()
           );
           if (replyComment == null
                   || !Integer.valueOf(1).equals(replyComment.getType())
                   || !comment.getTypeId().equals(replyComment.getTypeId())
                   || !Integer.valueOf(1).equals(replyComment.getIsCheck())) {
               return;
           }

           Long targetParentId = replyComment.getParentId();
           if(targetParentId == null){
               targetParentId = replyComment.getId();
           }

           if(!comment.getParentId().equals(targetParentId)
                   ||!comment.getReplyUserId().equals(replyComment.getCommentUserId())) {
               return;
           }
           // 回复通知发给目标评论的发表者
           recipientId = replyComment.getCommentUserId();
       }
       else {
           // 顶级评论不应带有回复对象
           if (comment.getReplyId() != null
                   || comment.getReplyUserId() != null) {
               return;
           }
       }
        // 没有收件人，或者自己回复自己，不发送通知
        if (recipientId == null
                || recipientId.equals(comment.getCommentUserId())) {
            return;
        }
        User recipient = userMapper.selectById(recipientId);

        if (recipient == null
                || !Integer.valueOf(0).equals(recipient.getIsDeleted())
                || !Integer.valueOf(0).equals(recipient.getIsDisable())) {
            return;
        }

        String email = recipient.getEmail();
        if (email == null || email.isBlank()) {
            log.info("通知收件用户邮箱为空，用户编号：{}", recipientId);
            return;
        }
        // 本地导入数据使用不可投递的占位邮箱，不产生无意义的发送和重试。
        if (email.trim().toLowerCase(Locale.ROOT).endsWith(".invalid")) {
            log.info("评论{}的收件使用学习占位邮箱，跳过邮件通知", id);
            return;
        }
        mailService.sendCommentNotice(
                email,
                article.getArticleTitle(),
                comment.getCommentContent()
        );
        log.info("评论{}通知邮件已提交发送", id);
    }
}
