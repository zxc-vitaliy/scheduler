package ru.sberbank.dttk.scheduler.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.stereotype.Component;
import ru.sberbank.dttk.scheduler.service.sweeper.DeadArchiverService;

/**
 * Quartz job that archives old DEAD tasks.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@DisallowConcurrentExecution
public class DeadArchiverJob implements Job {

    private final DeadArchiverService service;

    @Override
    public void execute(JobExecutionContext context) {
        int moved = service.archiveOldDead();
        if (moved > 0) {
            log.info("DeadArchiver: archived {} DEAD tasks", moved);
        }
    }
}
