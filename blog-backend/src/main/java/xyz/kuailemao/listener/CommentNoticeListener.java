package xyz.kuailemao.listener;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Locale;
import xyz.kuailemao.config.RabbitConfig;
import xyz.kuailemao.domain.entity.Article;
import xyz.kuailemao.domain.entity.Comment;
import xyz.kuailemao.domain.entity.CommentNotice;
import xyz.kuailemao.domain.entity.User;
import xyz.kuailemao.mapper.ArticleMapper;
import xyz.kuailemao.mapper.CommentMapper;
import xyz.kuailemao.mapper.CommentNoticeMapper;
import xyz.kuailemao.mapper.UserMapper;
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

    @Resource
    private CommentNoticeMapper commentNoticeMapper;

    /** 只有当前处理轮次可以更新状态，超时的旧消费者不能覆盖新结果。 */
    private boolean updateNoticeStatus(Long noticeId,
                                       Integer oldStatus,
                                       Integer newStatus,
                                       Integer retryCount) {

        UpdateWrapper<CommentNotice> update =
                new UpdateWrapper<>();

        update.eq("id", noticeId);
        update.eq("status", oldStatus);
        update.eq("retry_count", retryCount);

        update.set("status", newStatus);
        update.set("update_time", new Date());

        if (newStatus == 1) {
            // 处理中超过 10 分钟，允许定时任务重新投递。
            long nextTime = System.currentTimeMillis() + 10 * 60 * 1000;
            update.set("next_retry_time", new Date(nextTime));
        } else if (newStatus == 3) {
            // 发送失败后等待 2 分钟。
            long nextTime = System.currentTimeMillis() + 2 * 60 * 1000;
            update.set("next_retry_time", new Date(nextTime));
        }

        int rows = commentNoticeMapper.update(null, update);

        return rows == 1;
    }

    private boolean sendNotice(Long id) {

        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            log.info("评论不存在：{}", id);
            return false;
        }
       if(!Integer.valueOf(1).equals(comment.getType())||!Integer.valueOf(1).equals(comment.getIsCheck())) {
           return false;
       }
           Article article = articleMapper.selectById(comment.getTypeId());
       if(article == null||!Integer.valueOf(1).equals(article.getStatus())) {
           log.info("文章不存在：{}", comment.getTypeId());
           return false;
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
               return false;
           }

           if (comment.getReplyId() == null || comment.getReplyUserId() == null) {
               return false;
           }
           //查询直接回复的评论
           Comment replyComment = commentMapper.selectById(
               comment.getReplyId()
           );
           if (replyComment == null
                   || !Integer.valueOf(1).equals(replyComment.getType())
                   || !comment.getTypeId().equals(replyComment.getTypeId())
                   || !Integer.valueOf(1).equals(replyComment.getIsCheck())) {
               return false;
           }

           Long targetParentId = replyComment.getParentId();
           if(targetParentId == null){
               targetParentId = replyComment.getId();
           }

           if(!comment.getParentId().equals(targetParentId)
                   ||!comment.getReplyUserId().equals(replyComment.getCommentUserId())) {
               return false;
           }
           // 回复通知发给目标评论的发表者
           recipientId = replyComment.getCommentUserId();
       }
       else {
           // 顶级评论不应带有回复对象
           if (comment.getReplyId() != null
                   || comment.getReplyUserId() != null) {
               return false;
           }
       }
        // 没有收件人，或者自己回复自己，不发送通知
        if (recipientId == null
                || recipientId.equals(comment.getCommentUserId())) {
            return false;
        }
        User recipient = userMapper.selectById(recipientId);

        if (recipient == null
                || !Integer.valueOf(0).equals(recipient.getIsDeleted())
                || !Integer.valueOf(0).equals(recipient.getIsDisable())) {
            return false;
        }

        String email = recipient.getEmail();
        if (email == null || email.isBlank()) {
            log.info("通知收件用户邮箱为空，用户编号：{}", recipientId);
            return false;
        }
        // 本地导入数据使用不可投递的占位邮箱，不产生无意义的发送和重试。
        if (email.trim().toLowerCase(Locale.ROOT).endsWith(".invalid")) {
            log.info("评论{}的收件使用学习占位邮箱，跳过邮件通知", id);
            return false;
        }
        mailService.sendCommentNotice(
                email,
                article.getArticleTitle(),
                comment.getCommentContent()
        );
        log.info("评论{}通知邮件已提交发送", id);
        return true;
    }

    @RabbitListener(queues = RabbitConfig.COMMENT_QUEUE)
    public void receive(String message) {

        Long noticeId = Long.valueOf(message);
        CommentNotice notice = commentNoticeMapper.selectById(noticeId);
        if (notice == null) {
            log.warn("通知任务{}不存在，跳过处理", noticeId);
            return;
        }

        // 读出轮次后，仍然通过条件更新取得处理权。
        Integer retryCount = notice.getRetryCount();
        boolean acquired = updateNoticeStatus(noticeId, 0, 1, retryCount);

        if (!acquired) {
            return;
        }

        int finalStatus;

        try {
            Long commentId = notice.getCommentId();

            boolean sent = sendNotice(commentId);

            if (sent) {
                finalStatus = 2;
            } else {
                finalStatus = 4;
            }

        } catch (RuntimeException e) {

            log.error("通知任务{}处理失败，异常类型为{}",
                    noticeId,
                    e.getClass().getSimpleName());

            finalStatus = 3;
        }

        boolean updated = updateNoticeStatus(noticeId, 1, finalStatus, retryCount);
        if (!updated) {
            log.warn("通知任务{}的状态或轮次已变化，忽略第{}次重试对应的结果", noticeId, retryCount);
        }
    }
}
