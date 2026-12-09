package xyz.kuailemao.config;


import org.quartz.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.kuailemao.quartz.StudyLogJob;

@Configuration
public class QuartzConfig {

    @Bean
    public JobDetail studyLogJobDetail() {

        return JobBuilder.newJob(StudyLogJob.class)
                .withIdentity("studyLogJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger studyLogTrigger(JobDetail studyLogJobDetail) {

        return TriggerBuilder.newTrigger()
                .withIdentity("studyLogTrigger")
                .forJob(studyLogJobDetail)
                .withSchedule(
                        SimpleScheduleBuilder
                                .simpleSchedule()
                                .withIntervalInSeconds(10)
                                .repeatForever()
                )
                .build();
    }
}
