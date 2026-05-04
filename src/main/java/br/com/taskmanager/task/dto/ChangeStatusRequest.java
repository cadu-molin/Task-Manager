package br.com.taskmanager.task.dto;

import br.com.taskmanager.task.domain.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeStatusRequest(
    @NotNull(message = "Status é obrigatório")
    TaskStatus status
) {
}
