package xyz.kuailemao.quartz;

import lombok.extern.slf4j.Slf4j;
import org.quartz.JobExecutionContext;
import org.springframework.scheduling.quartz.QuartzJobBean;

@Slf4j
public class StudyLogJob extends QuartzJobBean {

    @Override
    protected void executeInternal(JobExecutionContext context) {

        log.info("学习定时任务：本次任务开始");

        log.info("学习定时任务：本次任务结束");
    }
}