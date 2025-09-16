package ru.sberbank.dttk.scheduler.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Task lease entity.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
@Entity
@Table(name = "task_lease", indexes = {
        @Index(name = "idx_lease_task", columnList = "task_id"),
        @Index(name = "idx_lease_worker", columnList = "worker_id")
})
public class TaskLeaseEntity {

    @Id
    @Column(name = "lease_id", nullable = false, updatable = false)
    UUID leaseId;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    TaskEntity task;

    @Column(name = "worker_id", nullable = false, length = 200)
    String workerId;

    @Column(name = "leased_ts", nullable = false)
    OffsetDateTime leasedTs;

    @Column(name = "lease_ttl_sec", nullable = false)
    int leaseTtlSec;

    @Version
    @Column(name = "version", nullable = false)
    long version;
}
