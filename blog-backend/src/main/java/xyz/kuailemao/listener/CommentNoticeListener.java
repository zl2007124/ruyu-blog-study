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
        User author = userMapper.selectById(article.getUserId());

        if (author == null
                || !Integer.valueOf(0).equals(author.getIsDeleted())
                || !Integer.valueOf(0).equals(author.getIsDisable())) {
            return;
        }
        String email = author.getEmail();
        if(email == null||email.isBlank())
        {
            log.info("作者邮箱为空：{}", author.getId());
            return;
        }
        // 本地导入数据使用不可投递的占位邮箱，不产生无意义的发送和重试。
        if (email.trim().toLowerCase(Locale.ROOT).endsWith(".invalid")) {
            log.info("评论{}的作者使用学习占位邮箱，跳过邮件通知", id);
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
