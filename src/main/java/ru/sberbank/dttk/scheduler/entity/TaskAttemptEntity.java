package ru.sberbank.dttk.scheduler.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import ru.sberbank.dttk.scheduler.dto.AttemptStatus;

import java.time.OffsetDateTime;

/**
 * Task attempt entity.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
@Entity
@Table(name = "task_attempt", indexes = {
        @Index(name = "idx_attempt_task_status", columnList = "task_id,status")
})
public class TaskAttemptEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    TaskEntity task;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    AttemptStatus status;

    @Column(name = "started_ts", nullable = false)
    OffsetDateTime startedTs;

    @Column(name = "finished_ts")
    OffsetDateTime finishedTs;

    @Column(name = "worker_id", nullable = false, length = 200)
    String workerId;

    @Column(name = "error_code", length = 200)
    String errorCode;

    @Column(name = "error_message")
    String errorMessage;

    @Version
    @Column(name = "version", nullable = false)
    long version;
}
