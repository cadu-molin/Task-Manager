package br.com.taskmanager.task.dto;

import br.com.taskmanager.task.domain.Priority;
import br.com.taskmanager.task.domain.Task;
import br.com.taskmanager.task.domain.TaskStatus;
import br.com.taskmanager.user.dto.UserResponse;

import java.time.LocalDateTime;
import java.util.UUID;

public record TaskResponse(
    UUID id,
    UUID projectId,
    String title,
    String description,
    TaskStatus status,
    Priority priority,
    UserResponse assignee,
    LocalDateTime deadline,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {
    public static TaskResponse from(Task task) {
        return new TaskResponse(
            task.getId(),
            task.getProject().getId(),
            task.getTitle(),
            task.getDescription(),
            task.getStatus(),
            task.getPriority(),
            task.getAssignee() != null ? UserResponse.from(task.getAssignee()) : null,
            task.getDeadline(),
            task.getCreatedAt(),
            task.getUpdatedAt()
        );
    }
}
