package ru.sberbank.dttk.scheduler.dto;

import java.util.List;

public record LeaseBatchResult(List<TaskRow> rows, boolean blockedExists) {
}
