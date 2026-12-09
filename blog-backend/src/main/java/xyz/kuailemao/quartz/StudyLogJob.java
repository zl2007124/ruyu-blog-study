package xyz.kuailemao.quartz;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.scheduling.quartz.QuartzJobBean;
import xyz.kuailemao.service.BlogStatisticsService;

@Slf4j
@DisallowConcurrentExecution
public class StudyLogJob extends QuartzJobBean {

    @Resource
    private BlogStatisticsService blogStatisticsService;

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        long startTime = System.nanoTime();
        log.info("学习定时任务：本次任务开始");

        try {
            blogStatisticsService.printStatistics();
        } catch (Exception e) {
            log.error("学习定时任务：任务执行失败", e);
            // 告诉 Quartz：本次执行失败
            throw new JobExecutionException(e);
        }
        finally {
            long elapsedNanos = System.nanoTime() - startTime;
            long elapsedMillis = elapsedNanos / 1_000_000;

            log.info("博客统计任务结束，耗时={}毫秒", elapsedMillis);
        }
    }
}