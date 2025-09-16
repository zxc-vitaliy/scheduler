package ru.sberbank.dttk.scheduler.dto;

import java.util.UUID;

/**
 * Task data transfer object.
 */
public record TaskDto(
        UUID taskId,
        String type,
        int priority,
        String payloadJson,
        UUID leaseId
) {
}
