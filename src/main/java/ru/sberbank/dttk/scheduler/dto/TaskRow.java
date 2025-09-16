package ru.sberbank.dttk.scheduler.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Represents a row from the task table.
 */
@Getter
@Setter
@RequiredArgsConstructor
public class TaskRow {
    private final UUID id;
    private final String taskType;
    private final int priority;
    private final String payloadJson;
    private UUID leaseId;
}
