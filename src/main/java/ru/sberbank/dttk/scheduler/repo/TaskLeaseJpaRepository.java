package ru.sberbank.dttk.scheduler.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import ru.sberbank.dttk.scheduler.entity.TaskLeaseEntity;

import java.util.UUID;

/**
 * JPA repo for task leases.
 */
@Repository
public interface TaskLeaseJpaRepository extends JpaRepository<TaskLeaseEntity, UUID> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    int deleteByLeaseIdAndTask_IdAndWorkerId(UUID leaseId, UUID taskId, String workerId);
}
