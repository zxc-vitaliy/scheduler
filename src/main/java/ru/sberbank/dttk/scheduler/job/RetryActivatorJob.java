package ru.sberbank.dttk.scheduler.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.stereotype.Component;
import ru.sberbank.dttk.scheduler.service.sweeper.RetryActivatorService;

/**
 * Quartz job that moves FAILED tasks back to IN_QUEUE.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@DisallowConcurrentExecution
public class RetryActivatorJob implements Job {

    private final RetryActivatorService service;

    @Override
    public void execute(JobExecutionContext context) {
        int moved = service.moveFailedReadyToQueue();
        if (moved > 0) {
            log.info("RetryActivator: moved {} tasks FAILED→IN_QUEUE", moved);
        }
    }
}
