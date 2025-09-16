package ru.sberbank.dttk.scheduler.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Negative acknowledgment item for failed tasks.
 */
public record NackItem(
        UUID taskId,
        UUID leaseId,
        String errorCode,
        String errorMessage,
        OffsetDateTime retryAt
) {
}
