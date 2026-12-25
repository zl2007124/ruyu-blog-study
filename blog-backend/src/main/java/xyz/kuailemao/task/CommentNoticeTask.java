package xyz.kuailemao.task;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import xyz.kuailemao.config.RabbitConfig;
import xyz.kuailemao.domain.entity.CommentNotice;
import xyz.kuailemao.mapper.CommentNoticeMapper;

import java.util.Date;
import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(name = "blog.comment-notice.retry-enabled", havingValue = "true", matchIfMissing = true)
public class CommentNoticeTask {

    private static final int MAX_RETRIES = 3;

    @Resource
    private CommentNoticeMapper commentNoticeMapper;
    @Resource
    private RabbitTemplate rabbitTemplate;

    // 每次扫描结束一分钟后再查，避免同一实例连续补发积压的任务。
    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    public void retryCommentNotice() {
        QueryWrapper<CommentNotice> query = new QueryWrapper<>();
        query.in("status", 0, 1, 3);
        query.lt("retry_count", MAX_RETRIES);
        query.le("next_retry_time", new Date());
        query.orderByAsc("next_retry_time", "id");
        query.last("LIMIT 100");

        List<CommentNotice> notices = commentNoticeMapper.selectList(query);
        for (CommentNotice notice : notices) {
            try {
                retryNotice(notice);
            } catch (RuntimeException e) {
                // 单条任务失败不影响本批其他任务。未达到上限的记录到期后还会被扫描。
                log.error("通知任务{}补偿失败，异常类型为{}", notice.getId(), e.getClass().getSimpleName());
            }
        }
    }

    private void retryNotice(CommentNotice notice) {
        Long noticeId = notice.getId();
        int retryCount = notice.getRetryCount();

        // 查询后任务可能已经完成，或已由另一台服务器补偿。
        UpdateWrapper<CommentNotice> update = new UpdateWrapper<>();
        update.eq("id", noticeId);
        update.eq("status", notice.getStatus());
        update.eq("retry_count", retryCount);
        update.le("next_retry_time", new Date());

        // 消费者只接收待处理任务。先单独提交这次更新，再投递原通知编号。
        update.set("status", 0);
        update.set("retry_count", retryCount + 1);
        update.set("next_retry_time", new Date(System.currentTimeMillis() + 2 * 60 * 1000));
        update.set("update_time", new Date());
        int rows = commentNoticeMapper.update(null, update);
        if (rows != 1) {
            return;
        }

        rabbitTemplate.convertAndSend(RabbitConfig.COMMENT_QUEUE, String.valueOf(noticeId));
    }
}
