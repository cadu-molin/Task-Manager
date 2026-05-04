package br.com.taskmanager.project.dto;

import br.com.taskmanager.project.domain.MemberRole;
import br.com.taskmanager.project.domain.ProjectMember;

import java.util.UUID;

public record MemberResponse(
    UUID userId,
    String name,
    String email,
    MemberRole role
) {
    public static MemberResponse from(ProjectMember member) {
        return new MemberResponse(
            member.getUser().getId(),
            member.getUser().getName(),
            member.getUser().getEmail(),
            member.getRole()
        );
    }
}
