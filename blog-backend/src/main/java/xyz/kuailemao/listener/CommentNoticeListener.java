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

        log.info("收到新评论通知，评论编号：{}", commentId);

        // 后续在这里处理通知任务
    }
}