package ru.sberbank.dttk.scheduler.repo;


/**
 * SQL snippets for leasing workflow.
 */
public class LeaseSql {

    public static final String SQL_LEASE_PICK = """
                WITH outstanding AS (
                    SELECT task_type, MAX(priority) AS top_prio
                      FROM task
                     WHERE status IN (:stInQueue, :stLeased)
                       AND task_type IN (:taskTypes)
                     GROUP BY task_type
                ),
                picked AS (
                    SELECT t.id
                      FROM task t
                      JOIN outstanding o
                        ON o.task_type = t.task_type
                       AND o.top_prio  = t.priority
                     WHERE t.status = :stInQueue
                       AND t.visible_after_ts <= now()
                       AND t.task_type IN (:taskTypes)
                     ORDER BY t.task_type ASC, t.priority DESC, t.created_ts ASC
                     LIMIT :limit
                     FOR UPDATE SKIP LOCKED
                ),
                upd AS (
                    UPDATE task tx
                       SET status = :stLeased,
                           updated_ts = now()
                      FROM picked p
                     WHERE tx.id = p.id
                    RETURNING tx.id, tx.task_type, tx.priority, tx.payload_json
                ),
                lease_ins AS (
                    INSERT INTO task_lease(task_id, lease_id, worker_id, leased_ts, lease_ttl_sec)
                    SELECT u.id, gen_random_uuid(), :workerId, now(), :ttlSec
                      FROM upd u
                    RETURNING task_id, lease_id
                ),
                attempt_ins AS (
                    INSERT INTO task_attempt(task_id, status, started_ts, worker_id)
                    SELECT u.id, :attRunning, now(), :workerId
                      FROM upd u
                    RETURNING task_id, id AS attempt_id
                )
                SELECT u.id,
                       u.task_type,
                       u.priority,
                       u.payload_json,
                       l.lease_id,
                       a.attempt_id
                  FROM upd u
                  JOIN lease_ins l   ON l.task_id = u.id
                  JOIN attempt_ins a ON a.task_id = u.id
            """;
}
