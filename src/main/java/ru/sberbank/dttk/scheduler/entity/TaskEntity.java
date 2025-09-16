package ru.sberbank.dttk.scheduler.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.sberbank.dttk.scheduler.dto.TaskStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Task table entity.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
@Entity
@Table(name = "task", indexes = {
        @Index(name = "idx_task_type_prio", columnList = "task_type,priority"),
        @Index(name = "idx_task_visible_after", columnList = "visible_after_ts")
})
public class TaskEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    UUID id;

    @Column(name = "task_type", nullable = false, length = 200)
    String taskType;

    @Column(name = "priority", nullable = false)
    int priority;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    TaskStatus status;

    @Column(name = "attempts", nullable = false)
    int attempts;

    @Column(name = "max_attempts", nullable = false)
    int maxAttempts;

    @Column(name = "visible_after_ts", nullable = false)
    OffsetDateTime visibleAfterTs;

    @Column(name = "created_ts", nullable = false, updatable = false)
    OffsetDateTime createdTs;

    @Column(name = "updated_ts", nullable = false)
    OffsetDateTime updatedTs;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload_json", columnDefinition = "jsonb", nullable = false)
    String payloadJson;

    @Version
    @Column(name = "version", nullable = false)
    long version;
}
