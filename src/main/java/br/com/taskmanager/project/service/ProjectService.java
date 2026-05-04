package br.com.taskmanager.project.service;

import br.com.taskmanager.project.domain.Project;
import br.com.taskmanager.project.domain.ProjectMember;
import br.com.taskmanager.project.dto.*;
import br.com.taskmanager.project.repository.ProjectRepository;
import br.com.taskmanager.shared.exception.BusinessRuleException;
import br.com.taskmanager.shared.exception.ResourceNotFoundException;
import br.com.taskmanager.shared.security.SecurityUtils;
import br.com.taskmanager.user.domain.User;
import br.com.taskmanager.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectSecurityService projectSecurity;
    private final UserService userService;

    public ProjectResponse create(CreateProjectRequest request) {
        User owner = userService.getEntityById(SecurityUtils.getCurrentUserId());
        Project project = new Project(request.name(), request.description(), owner);
        return ProjectResponse.from(projectRepository.save(project));
    }

    @Transactional(readOnly = true)
    public Page<ProjectResponse> listMyProjects(Pageable pageable) {
        UUID userId = SecurityUtils.getCurrentUserId();

        return projectRepository.findAllByMemberUserId(userId, pageable)
            .map(ProjectResponse::summary);
    }

    @Transactional(readOnly = true)
    public ProjectResponse findById(UUID projectId) {
        projectSecurity.requireMembership(projectId);
        Project project = getProjectOrThrow(projectId);

        return ProjectResponse.from(project);
    }

    public ProjectResponse update(UUID projectId, UpdateProjectRequest request) {
        projectSecurity.requireAdmin(projectId);
        Project project = getProjectOrThrow(projectId);
        project.update(request.name(), request.description());

        return ProjectResponse.from(projectRepository.save(project));
    }

    public void delete(UUID projectId) {
        Project project = getProjectOrThrow(projectId);
        UUID currentUserId = SecurityUtils.getCurrentUserId();

        if (!project.getOwner().getId().equals(currentUserId)) {
            throw new AccessDeniedException("Apenas o dono do projeto pode excluí-lo");
        }

        projectRepository.delete(project);
    }

    public MemberResponse addMember(UUID projectId, AddMemberRequest request) {
        projectSecurity.requireAdmin(projectId);

        Project project = getProjectOrThrow(projectId);
        User user = userService.getEntityById(request.userId());

        boolean alreadyExists = project.getMembers().stream()
            .anyMatch(m -> m.getUser().getId().equals(user.getId()));

        if (alreadyExists) {
            throw new BusinessRuleException("Usuário já é membro deste projeto");
        }

        project.addMember(user, request.role());
        Project saved = projectRepository.save(project);
        ProjectMember added = saved.getMembers().stream()
            .filter(m -> m.getUser().getId().equals(user.getId()))
            .findFirst()
            .orElseThrow();

        return MemberResponse.from(added);
    }

    public void removeMember(UUID projectId, UUID userId) {
        projectSecurity.requireAdmin(projectId);

        Project project = getProjectOrThrow(projectId);
        project.removeMember(userId);

        projectRepository.save(project);
    }

    private Project getProjectOrThrow(UUID projectId) {
        return projectRepository.findById(projectId)
            .orElseThrow(() -> new ResourceNotFoundException("Projeto", projectId));
    }
}
