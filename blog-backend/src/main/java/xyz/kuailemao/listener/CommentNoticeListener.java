package xyz.kuailemao.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import xyz.kuailemao.config.RabbitConfig;

@Slf4j
@Component
public class CommentNoticeListener {

    @RabbitListener(queues = RabbitConfig.COMMENT_QUEUE)
    public void receive(String commentId) {

        log.info("开始处理评论消息：{}", commentId);

        log.info("评论通知处理成功：{}", commentId);
    }
}
