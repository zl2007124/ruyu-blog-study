package xyz.kuailemao.quartz;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.scheduling.quartz.QuartzJobBean;
import xyz.kuailemao.service.ArticleVisitService;
import xyz.kuailemao.service.BlogStatisticsService;

@Slf4j
@DisallowConcurrentExecution
public class StudyLogJob extends QuartzJobBean {

    @Resource
    private ArticleVisitService articleVisitService;

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        long startTime = System.nanoTime();
        log.info("文章浏览量同步任务：本次任务开始");

        try {
            articleVisitService.syncVisitCount();
        } catch (Exception e) {
            log.error("文章浏览量同步任务：任务执行失败", e);
            // 告诉 Quartz：本次执行失败
            throw new JobExecutionException(e);
        }
        finally {
            long elapsedNanos = System.nanoTime() - startTime;
            long elapsedMillis = elapsedNanos / 1_000_000;

            log.info("文章浏览量同步任务结束，耗时={}毫秒", elapsedMillis);
        }
    }
}