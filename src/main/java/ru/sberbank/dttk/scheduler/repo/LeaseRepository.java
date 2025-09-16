package ru.sberbank.dttk.scheduler.repo;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.sberbank.dttk.scheduler.dto.LeaseBatchResult;
import ru.sberbank.dttk.scheduler.dto.LeaseFilter;
import ru.sberbank.dttk.scheduler.dto.TaskRow;

import java.time.Duration;
import java.util.UUID;

import static ru.sberbank.dttk.scheduler.repo.LeaseSql.SQL_LEASE_PICK;

/**
 * Native leasing (CTE + SKIP LOCKED + RETURNING).
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class LeaseRepository {

    NamedParameterJdbcTemplate jdbc;
    TaskJpaRepository taskJpaRepository;

    /**
     * Picks a batch and creates lease + attempt (native SQL).
     */
    @Transactional
    public LeaseBatchResult leaseBatch(String workerId, int batchSize, Duration ttl, LeaseFilter filter) {
        int ttlSec = Math.max(1, Math.toIntExact(ttl.toSeconds()));
        var p = new MapSqlParameterSource()
                .addValue("stInQueue", "IN_QUEUE")
                .addValue("stLeased", "LEASED")
                .addValue("attRunning", "RUNNING")
                .addValue("limit", batchSize)
                .addValue("workerId", workerId)
                .addValue("ttlSec", ttlSec)
                .addValue("taskTypes", filter.taskType());

        var rows = jdbc.query(SQL_LEASE_PICK, p, (rs, rn) -> {
            var row = new TaskRow(
                    rs.getObject("id", UUID.class),
                    rs.getString("task_type"),
                    rs.getInt("priority"),
                    rs.getString("payload_json")
            );
            row.setLeaseId(rs.getObject("lease_id", UUID.class));
            return row;
        });

        boolean blockedExists = taskJpaRepository.blockedExists(filter.taskType());
        return new LeaseBatchResult(rows, blockedExists);
    }
}
