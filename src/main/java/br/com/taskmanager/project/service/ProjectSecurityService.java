package br.com.taskmanager.project.service;

import br.com.taskmanager.project.domain.MemberRole;
import br.com.taskmanager.project.repository.ProjectMemberRepository;
import br.com.taskmanager.shared.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProjectSecurityService {

    private final ProjectMemberRepository memberRepository;

    public void requireMembership(UUID projectId) {
        UUID userId = SecurityUtils.getCurrentUserId();

        if (!memberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new AccessDeniedException("Você não é membro deste projeto");
        }
    }

    public MemberRole requireMembershipAndGetRole(UUID projectId) {
        UUID userId = SecurityUtils.getCurrentUserId();

        return memberRepository.findRoleByProjectIdAndUserId(projectId, userId)
            .orElseThrow(() -> new AccessDeniedException("Você não é membro deste projeto"));
    }

    public void requireAdmin(UUID projectId) {
        if (requireMembershipAndGetRole(projectId) != MemberRole.ADMIN) {
            throw new AccessDeniedException("Apenas ADMIN do projeto pode realizar esta ação");
        }
    }
}
