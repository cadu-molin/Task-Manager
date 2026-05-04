package br.com.taskmanager.project.dto;

import br.com.taskmanager.project.domain.Project;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ProjectResponse(
    UUID id,
    String name,
    String description,
    UUID ownerId,
    String ownerName,
    List<MemberResponse> members,
    LocalDateTime createdAt
) {
    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
            project.getId(),
            project.getName(),
            project.getDescription(),
            project.getOwner().getId(),
            project.getOwner().getName(),
            project.getMembers().stream().map(MemberResponse::from).toList(),
            project.getCreatedAt()
        );
    }

    public static ProjectResponse summary(Project project) {
        return new ProjectResponse(
            project.getId(),
            project.getName(),
            project.getDescription(),
            project.getOwner().getId(),
            project.getOwner().getName(),
            List.of(),
            project.getCreatedAt()
        );
    }
}
