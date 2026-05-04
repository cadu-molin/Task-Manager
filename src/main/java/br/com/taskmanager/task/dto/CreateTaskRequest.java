package br.com.taskmanager.task.dto;

import br.com.taskmanager.task.domain.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreateTaskRequest(
    @NotBlank(message = "Título é obrigatório")
    @Size(max = 200, message = "Título deve ter no máximo 200 caracteres")
    String title,

    @Size(max = 5000, message = "Descrição deve ter no máximo 5000 caracteres")
    String description,

    @NotNull(message = "Prioridade é obrigatória")
    Priority priority,

    UUID assigneeId,

    LocalDateTime deadline
) {
}
