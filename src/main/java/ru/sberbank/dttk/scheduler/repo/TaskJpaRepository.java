package ru.sberbank.dttk.scheduler.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.sberbank.dttk.scheduler.dto.TaskStatus;
import ru.sberbank.dttk.scheduler.entity.TaskEntity;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * JPA repo for tasks.
 */
@Repository
public interface TaskJpaRepository extends JpaRepository<TaskEntity, UUID> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
                update TaskEntity t
                   set t.status = :stSucceeded,
                       t.updatedTs = CURRENT_TIMESTAMP
                 where t.id = :taskId
            """)
    int markSucceeded(@Param("taskId") UUID taskId,
                      @Param("stSucceeded") TaskStatus stSucceeded);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
                update TaskEntity t
                   set t.attempts = t.attempts + 1,
                       t.status = case when (t.attempts + 1) >= t.maxAttempts then :stDead else :stInQueue end,
                       t.visibleAfterTs = case when (t.attempts + 1) >= t.maxAttempts then t.visibleAfterTs else :retryAt end,
                       t.updatedTs = CURRENT_TIMESTAMP
                 where t.id = :taskId
            """)
    int failAndRequeueOrDead(@Param("taskId") UUID taskId,
                             @Param("retryAt") OffsetDateTime retryAt,
                             @Param("stDead") TaskStatus stDead,
                             @Param("stInQueue") TaskStatus stInQueue);

    @Query("""
                select case when count(t) > 0 then true else false end
                  from TaskEntity t
                 where t.status IN ('IN_QUEUE', 'LEASED')
                   and t.visibleAfterTs <= CURRENT_TIMESTAMP
                   and t.taskType in :taskTypes
                   and t.priority < (
                        select max(t2.priority)
                          from TaskEntity t2
                         where t2.taskType = t.taskType
                           and t2.status in ('IN_QUEUE', 'LEASED')
                   )
            """)
    boolean blockedExists(@Param("taskTypes") List<String> taskTypes);
}
