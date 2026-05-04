package br.com.taskmanager.project.dto;

import br.com.taskmanager.project.domain.MemberRole;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddMemberRequest(
    @NotNull(message = "userId é obrigatório")
    UUID userId,

    @NotNull(message = "role é obrigatório")
    MemberRole role
) {
}
