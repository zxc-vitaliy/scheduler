package ru.sberbank.dttk.scheduler.dto;

import java.util.List;

/**
 * Result of leasing tasks.
 */
public record LeaseResult(List<TaskDto> items, boolean blockedExists) {
}
