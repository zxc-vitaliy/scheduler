package ru.sberbank.dttk.scheduler.service.sweeper;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaseGcService {

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    public LeaseGcService(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    @Transactional
    public int reclaimExpiredLeases() {
        List<UUID> expired = jdbc.query("""
            SELECT task_id
            FROM task_lease
            WHERE leased_ts + (lease_ttl_sec || ' seconds')::interval < now()
            """, (rs, rn) -> rs.getObject("task_id", java.util.UUID.class));

        if (expired.isEmpty()) return 0;

        var p = new MapSqlParameterSource("ids", expired);

        namedJdbc.update("DELETE FROM task_lease WHERE task_id IN (:ids)", p);

        int updated = namedJdbc.update("""
            UPDATE task
               SET status='IN_QUEUE', visible_after_ts=now(), updated_ts=now()
             WHERE id IN (:ids) AND status='LEASED'
            """, p);

        namedJdbc.update("""
            UPDATE task_attempt
               SET finished_ts=now(), status='FAILED', error_code='LEASE_EXPIRED'
             WHERE task_id IN (:ids) AND status='RUNNING'
            """, p);

        return updated;
    }
}


