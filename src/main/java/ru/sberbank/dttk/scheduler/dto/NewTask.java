package ru.sberbank.dttk.scheduler.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * New task to be enqueued.
 */
public record NewTask(
        UUID id,
        int priority,
        String taskType,
        Integer maxAttempts,
        OffsetDateTime visibleAfter,
        String payloadJson
) {
}
