package ru.sberbank.dttk.scheduler.service.sweeper;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RetryActivatorService {

    private final JdbcTemplate jdbc;

    public RetryActivatorService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public int moveFailedReadyToQueue() {
        return jdbc.update("""
            UPDATE task
               SET status='IN_QUEUE', updated_ts=now()
             WHERE status='FAILED' AND visible_after_ts <= now()
            """);
    }
}
