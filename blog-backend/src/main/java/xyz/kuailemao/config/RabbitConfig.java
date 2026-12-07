package xyz.kuailemao.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    // 正常消息队列，使用新名称
    public static final String COMMENT_QUEUE =
            "study.blog.comment.notice.v2";

    // 死信交换机
    public static final String COMMENT_DEAD_EXCHANGE =
            "study.blog.comment.dead.exchange";

    // 死信队列
    public static final String COMMENT_DEAD_QUEUE =
            "study.blog.comment.dead.queue";

    // 死信的路由标识
    public static final String COMMENT_DEAD_KEY =
            "comment.failed";

    @Bean
    public Queue commentNoticeQueue() {

        return QueueBuilder.durable(COMMENT_QUEUE)
                .deadLetterExchange(COMMENT_DEAD_EXCHANGE)
                .deadLetterRoutingKey(COMMENT_DEAD_KEY)
                .build();
    }

    @Bean
    public DirectExchange commentDeadExchange() {

        return new DirectExchange(
                COMMENT_DEAD_EXCHANGE,
                true,
                false
        );
    }

    @Bean
    public Queue commentDeadQueue() {
        return QueueBuilder.durable(COMMENT_DEAD_QUEUE)
                .build();
    }

    @Bean
    public Binding commentDeadBinding() {

        return BindingBuilder
                .bind(commentDeadQueue())
                .to(commentDeadExchange())
                .with(COMMENT_DEAD_KEY);
    }
}
