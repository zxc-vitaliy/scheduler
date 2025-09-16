package ru.sberbank.dttk.scheduler.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.quartz.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import ru.sberbank.dttk.scheduler.job.DeadArchiverJob;
import ru.sberbank.dttk.scheduler.job.LeaseGcJob;
import ru.sberbank.dttk.scheduler.job.RetryActivatorJob;

/**
 * Registers maintenance Quartz jobs based on properties.
 */
@Configuration
@EnableConfigurationProperties(QuartzSweeperConfig.SweeperProperties.class)
@RequiredArgsConstructor
public class QuartzSweeperConfig {

    private final Scheduler scheduler;
    private final SweeperProperties props;

    /**
     * Schedules sweepers on startup.
     */
    @PostConstruct
    public void scheduleSweeperJobs() throws SchedulerException {
        scheduleEverySeconds("leaseGc", "leaseGcTrigger", LeaseGcJob.class, props.getLeaseGcIntervalSec());

        if (props.isEnableRetryActivator()) {
            scheduleEverySeconds("retryActivator", "retryActivatorTrigger", RetryActivatorJob.class, props.getRetryIntervalSec());
        }

        if (props.isEnableDeadArchiver()) {
            scheduleCron("deadArchiver", "deadArchiverTrigger", DeadArchiverJob.class, props.getDeadArchiverCron());
        }
    }

    /**
     * Schedules a job with a fixed-second interval.
     */
    private void scheduleEverySeconds(String jobName, String triggerName,
                                      Class<? extends Job> jobClass, int seconds) throws SchedulerException {
        JobDetail job = JobBuilder.newJob(jobClass).withIdentity(jobName).build();
        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(triggerName)
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInSeconds(seconds)
                        .repeatForever()
                        .withMisfireHandlingInstructionNextWithExistingCount())
                .startNow()
                .build();
        if (!scheduler.checkExists(job.getKey())) {
            scheduler.scheduleJob(job, trigger);
        }
    }

    /**
     * Schedules a job by cron expression.
     */
    private void scheduleCron(String jobName, String triggerName,
                              Class<? extends Job> jobClass, String cron) throws SchedulerException {
        JobDetail job = JobBuilder.newJob(jobClass).withIdentity(jobName).build();
        Trigger trigger = TriggerBuilder.newTrigger()
                .withIdentity(triggerName)
                .withSchedule(CronScheduleBuilder.cronSchedule(cron))
                .startNow()
                .build();
        if (!scheduler.checkExists(job.getKey())) {
            scheduler.scheduleJob(job, trigger);
        }
    }

    /**
     * Sweeper settings.
     */
    @Data
    @ConfigurationProperties(prefix = "scheduler.sweeper")
    public static class SweeperProperties {
        private int leaseGcIntervalSec = 10;
        private boolean enableRetryActivator = false;
        private int retryIntervalSec = 15;
        private boolean enableDeadArchiver = false;
        private String deadArchiverCron = "0 */10 * * * ?";
        private int deadRetentionDays = 7;
    }
}
