package br.com.taskmanager.task.dto;

import br.com.taskmanager.task.domain.TaskHistory;

import java.time.LocalDateTime;
import java.util.UUID;

public record TaskHistoryResponse(
    UUID id,
    String field,
    String oldValue,
    String newValue,
    UUID changedById,
    String changedByName,
    LocalDateTime changedAt
) {
    public static TaskHistoryResponse from(TaskHistory history) {
        return new TaskHistoryResponse(
            history.getId(),
            history.getField(),
            history.getOldValue(),
            history.getNewValue(),
            history.getChangedBy().getId(),
            history.getChangedBy().getName(),
            history.getChangedAt()
        );
    }
}
