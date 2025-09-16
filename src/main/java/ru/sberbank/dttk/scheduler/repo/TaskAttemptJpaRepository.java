package ru.sberbank.dttk.scheduler.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.sberbank.dttk.scheduler.dto.AttemptStatus;
import ru.sberbank.dttk.scheduler.entity.TaskAttemptEntity;

import java.util.UUID;

/**
 * JPA repo for task attempts.
 */
@Repository
public interface TaskAttemptJpaRepository extends JpaRepository<TaskAttemptEntity, Long> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
                update TaskAttemptEntity a
                   set a.finishedTs = CURRENT_TIMESTAMP,
                       a.status = :attSucceeded
                 where a.task.id = :taskId
                   and a.status = :attRunning
                   and a.workerId = :workerId
            """)
    int finishAsSucceeded(@Param("taskId") UUID taskId,
                          @Param("workerId") String workerId,
                          @Param("attSucceeded") AttemptStatus attSucceeded,
                          @Param("attRunning") AttemptStatus attRunning);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
                update TaskAttemptEntity a
                   set a.finishedTs = CURRENT_TIMESTAMP,
                       a.status = :attFailed,
                       a.errorCode = :errorCode,
                       a.errorMessage = :errorMessage
                 where a.task.id = :taskId
                   and a.status = :attRunning
                   and a.workerId = :workerId
            """)
    int finishAsFailed(@Param("taskId") UUID taskId,
                       @Param("workerId") String workerId,
                       @Param("attFailed") AttemptStatus attFailed,
                       @Param("attRunning") AttemptStatus attRunning,
                       @Param("errorCode") String errorCode,
                       @Param("errorMessage") String errorMessage);
}
