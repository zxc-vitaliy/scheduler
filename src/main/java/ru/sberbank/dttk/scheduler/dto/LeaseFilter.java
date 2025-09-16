package ru.sberbank.dttk.scheduler.dto;

import java.util.List;

/**
 * Filter for leasing tasks.
 */
public record LeaseFilter(List<String> taskType) {
}
