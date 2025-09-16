package ru.sberbank.dttk.scheduler.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.stereotype.Component;
import ru.sberbank.dttk.scheduler.service.sweeper.LeaseGcService;

/**
 * Quartz job that reclaims expired leases.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@DisallowConcurrentExecution
public class LeaseGcJob implements Job {

    private final LeaseGcService leaseGcService;

    @Override
    public void execute(JobExecutionContext context) {
        int reclaimed = leaseGcService.reclaimExpiredLeases();
        if (reclaimed > 0) {
            log.info("Lease GC: reclaimed {} expired leases", reclaimed);
        }
    }
}
