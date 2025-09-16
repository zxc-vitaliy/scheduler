package ru.sberbank.dttk.scheduler.service;

import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import ru.sberbank.dttk.scheduler.backoff.BackoffPolicy;
import ru.sberbank.dttk.scheduler.dto.*;
import ru.sberbank.dttk.scheduler.entity.TaskEntity;
import ru.sberbank.dttk.scheduler.repo.LeaseRepository;
import ru.sberbank.dttk.scheduler.repo.TaskAttemptJpaRepository;
import ru.sberbank.dttk.scheduler.repo.TaskJpaRepository;
import ru.sberbank.dttk.scheduler.repo.TaskLeaseJpaRepository;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Task queue service (JPA + native leasing).
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TaskService {

    static final int DEFAULT_MAX_ATTEMPTS = 5;

    TaskJpaRepository taskRepo;
    TaskAttemptJpaRepository attemptRepo;
    TaskLeaseJpaRepository leaseRepo;
    LeaseRepository leaseNative;

    BackoffPolicy backoff = BackoffPolicy.builder()
            .minDelay(Duration.ofSeconds(30))
            .maxDelay(Duration.ofMinutes(30))
            .factor(2.0)
            .jitter(0.2)
            .build();

    /**
     * Inserts tasks via JPA.
     */
    @Transactional
    public List<UUID> enqueue(@NotNull List<NewTask> tasks) {
        if (CollectionUtils.isEmpty(tasks)) return List.of();

        var now = OffsetDateTime.now();
        var entities = tasks.stream().map(t -> {
            UUID id = Optional.ofNullable(t.id()).orElseGet(UUID::randomUUID);
            int maxAttempts = Optional.ofNullable(t.maxAttempts()).orElse(DEFAULT_MAX_ATTEMPTS);
            var visibleAfter = Optional.ofNullable(t.visibleAfter()).orElse(now);

            validateNewTask(t);

            return TaskEntity.builder()
                    .id(id)
                    .taskType(t.taskType())
                    .priority(t.priority())
                    .status(TaskStatus.IN_QUEUE)
                    .attempts(0)
                    .maxAttempts(maxAttempts)
                    .visibleAfterTs(visibleAfter)
                    .createdTs(now)
                    .updatedTs(now)
                    .payloadJson(t.payloadJson())
                    .version(0L)
                    .build();
        }).collect(Collectors.toList());

        taskRepo.saveAll(entities);
        return entities.stream().map(TaskEntity::getId).toList();
    }

    private void validateNewTask(NewTask t) {
        Objects.requireNonNull(t, "task");
        if (!StringUtils.hasText(t.taskType())) {
            throw new IllegalArgumentException("taskType is required");
        }
        if (t.payloadJson() == null) {
            throw new IllegalArgumentException("payloadJson must not be null");
        }
    }

    /**
     * Leases tasks using native leasing.
     */
    @Transactional
    public LeaseResult lease(String workerId, int batchSize, Duration leaseTtl, LeaseFilter filter) {
        if (!StringUtils.hasText(workerId)) throw new IllegalArgumentException("workerId is required");
        if (batchSize <= 0 || batchSize > 10_000) throw new IllegalArgumentException("batchSize must be 1..10000");
        if (leaseTtl.isNegative() || leaseTtl.isZero()) throw new IllegalArgumentException("leaseTtl must be > 0");
        if (filter == null || filter.taskType() == null || filter.taskType().isEmpty()) {
            throw new IllegalArgumentException("filter.taskType must be non-empty");
        }

        var res = leaseNative.leaseBatch(workerId, batchSize, leaseTtl, filter);

        var items = res.rows().stream()
                .map(r -> new TaskDto(r.getId(), r.getTaskType(), r.getPriority(), r.getPayloadJson(), r.getLeaseId()))
                .toList();

        return new LeaseResult(items, res.blockedExists());
    }

    /**
     * Acknowledge: delete lease -> mark task succeeded -> finish attempt as SUCCEEDED.
     */
    @Transactional
    public void ack(@NotNull String workerId, @NotNull List<AckItem> items) {
        if (!StringUtils.hasText(workerId)) throw new IllegalArgumentException("workerId is required");
        if (CollectionUtils.isEmpty(items)) return;

        for (AckItem it : items) {
            Objects.requireNonNull(it.taskId(), "taskId");
            Objects.requireNonNull(it.leaseId(), "leaseId");

            int deleted = leaseRepo.deleteByLeaseIdAndTask_IdAndWorkerId(it.leaseId(), it.taskId(), workerId);
            if (deleted == 0) continue;

            taskRepo.markSucceeded(it.taskId(), TaskStatus.SUCCEEDED);
            attemptRepo.finishAsSucceeded(it.taskId(), workerId, AttemptStatus.SUCCEEDED, AttemptStatus.RUNNING);
        }
    }

    /**
     * Nack: delete lease -> requeue/mark DEAD -> finish attempt as FAILED.
     */
    @Transactional
    public void nack(@NotNull String workerId, @NotNull List<NackItem> items) {
        if (!StringUtils.hasText(workerId)) throw new IllegalArgumentException("workerId is required");
        if (CollectionUtils.isEmpty(items)) return;

        var now = OffsetDateTime.now();

        for (NackItem it : items) {
            Objects.requireNonNull(it.taskId(), "taskId");
            Objects.requireNonNull(it.leaseId(), "leaseId");

            int deleted = leaseRepo.deleteByLeaseIdAndTask_IdAndWorkerId(it.leaseId(), it.taskId(), workerId);
            if (deleted == 0) continue;

            var task = taskRepo.findById(it.taskId()).orElse(null);
            if (task == null) continue;

            var attemptsMade = task.getAttempts();
            var retryAt = it.retryAt() != null ? it.retryAt() : backoff.nextVisibleAt(now, attemptsMade);

            taskRepo.failAndRequeueOrDead(it.taskId(), retryAt, TaskStatus.DEAD, TaskStatus.IN_QUEUE);

            attemptRepo.finishAsFailed(
                    it.taskId(),
                    workerId,
                    AttemptStatus.FAILED,
                    AttemptStatus.RUNNING,
                    it.errorCode(),
                    it.errorMessage()
            );
        }
    }
}
