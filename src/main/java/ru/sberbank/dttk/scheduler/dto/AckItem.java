package ru.sberbank.dttk.scheduler.dto;

import java.util.UUID;

/**
 * Ack item for task acknowledgment.
 */
public record AckItem(UUID taskId, UUID leaseId) { }
