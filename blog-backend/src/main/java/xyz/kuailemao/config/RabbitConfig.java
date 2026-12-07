package xyz.kuailemao.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String COMMENT_QUEUE = "study.blog.comment.notice";

    @Bean
    public Queue commentNoticeQueue() {
        return new Queue(COMMENT_QUEUE, true);
    }
}
