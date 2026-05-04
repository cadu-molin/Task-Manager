package br.com.taskmanager.task.service;

import br.com.taskmanager.project.domain.MemberRole;
import br.com.taskmanager.project.domain.Project;
import br.com.taskmanager.project.repository.ProjectMemberRepository;
import br.com.taskmanager.project.repository.ProjectRepository;
import br.com.taskmanager.project.service.ProjectSecurityService;
import br.com.taskmanager.shared.exception.BusinessRuleException;
import br.com.taskmanager.shared.exception.ResourceNotFoundException;
import br.com.taskmanager.shared.security.SecurityUtils;
import br.com.taskmanager.task.domain.Priority;
import br.com.taskmanager.task.domain.Task;
import br.com.taskmanager.task.domain.TaskHistory;
import br.com.taskmanager.task.domain.TaskStatus;
import br.com.taskmanager.task.dto.*;
import br.com.taskmanager.task.repository.TaskHistoryRepository;
import br.com.taskmanager.task.repository.TaskRepository;
import br.com.taskmanager.user.domain.User;
import br.com.taskmanager.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskService {

    private static final int WIP_LIMIT = 5;

    private final TaskRepository taskRepository;
    private final TaskHistoryRepository historyRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectSecurityService projectSecurity;
    private final UserService userService;

    @Transactional
    public TaskResponse create(UUID projectId, CreateTaskRequest request) {
        projectSecurity.requireMembership(projectId);

        Project project = getProjectOrThrow(projectId);
        User assignee = resolveAssignee(projectId, request.assigneeId());

        if (assignee != null) {
            validateWipLimit(request.assigneeId(), projectId);
        }

        Task task = new Task(project, request.title(), request.description(),
                request.priority(), assignee, request.deadline());

        return TaskResponse.from(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse update(UUID projectId, UUID taskId, UpdateTaskRequest request) {
        projectSecurity.requireMembership(projectId);

        Task task = getTaskOrThrow(projectId, taskId);
        User actor = userService.getEntityById(SecurityUtils.getCurrentUserId());

        UUID currentAssigneeId = task.getAssignee() != null ? task.getAssignee().getId() : null;
        boolean assigneeChanged = !Objects.equals(currentAssigneeId, request.assigneeId());

        User newAssignee = resolveAssignee(projectId, request.assigneeId());
        if (assigneeChanged && newAssignee != null && task.getStatus() == TaskStatus.IN_PROGRESS) {
            validateWipLimit(newAssignee.getId(), projectId);
        }

        recordChange(task, actor, "title", task.getTitle(), request.title());
        recordChange(task, actor, "priority", task.getPriority().name(), request.priority().name());
        recordChange(task, actor, "assignee",
                currentAssigneeId != null ? currentAssigneeId.toString() : null,
                request.assigneeId() != null ? request.assigneeId().toString() : null);

        task.updateDetails(request.title(), request.description(), request.priority(), request.deadline());
        task.assignTo(newAssignee);

        return TaskResponse.from(taskRepository.save(task));
    }

    @Transactional
    public TaskResponse changeStatus(UUID projectId, UUID taskId, ChangeStatusRequest request) {
        MemberRole role = projectSecurity.requireMembershipAndGetRole(projectId);
        Task task = getTaskOrThrow(projectId, taskId);
        User actor = userService.getEntityById(SecurityUtils.getCurrentUserId());

        if (request.status() == TaskStatus.IN_PROGRESS
                && task.getStatus() != TaskStatus.IN_PROGRESS
                && task.getAssignee() != null) {
            validateWipLimit(task.getAssignee().getId(), projectId);
        }

        TaskStatus oldStatus = task.getStatus();
        task.changeStatus(request.status(), role);
        recordChange(task, actor, "status", oldStatus.name(), request.status().name());

        return TaskResponse.from(taskRepository.save(task));
    }

    @Transactional
    public void delete(UUID projectId, UUID taskId) {
        projectSecurity.requireMembership(projectId);

        Task task = getTaskOrThrow(projectId, taskId);

        taskRepository.delete(task);
    }

    @Transactional(readOnly = true)
    public TaskResponse findById(UUID projectId, UUID taskId) {
        projectSecurity.requireMembership(projectId);

        return TaskResponse.from(getTaskOrThrow(projectId, taskId));
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> list(UUID projectId, TaskStatus status, Priority priority,
                                   UUID assigneeId, LocalDateTime startDate, LocalDateTime endDate,
                                   Pageable pageable) {
        projectSecurity.requireMembership(projectId);

        return taskRepository.findWithFilters(projectId, status, priority, assigneeId,
                        startDate, endDate, pageable)
                .map(TaskResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> search(UUID projectId, String query, Pageable pageable) {
        projectSecurity.requireMembership(projectId);

        if (query == null || query.isBlank()) {
            throw new BusinessRuleException("O parâmetro 'q' é obrigatório para busca");
        }

        return taskRepository.search(projectId, query.trim(), pageable)
                .map(TaskResponse::from);
    }

    @Transactional(readOnly = true)
    public ProjectReportResponse report(UUID projectId) {
        projectSecurity.requireMembership(projectId);

        Map<TaskStatus, Long> byStatus = new EnumMap<>(TaskStatus.class);
        for (TaskStatus s : TaskStatus.values()) {
            byStatus.put(s, 0L);
        }

        taskRepository.countByStatusForProject(projectId)
                .forEach(c -> byStatus.put(c.getKey(), c.getValue()));

        Map<Priority, Long> byPriority = new EnumMap<>(Priority.class);
        for (Priority p : Priority.values()) {
            byPriority.put(p, 0L);
        }

        taskRepository.countByPriorityForProject(projectId)
                .forEach(c -> byPriority.put(c.getKey(), c.getValue()));

        return new ProjectReportResponse(byStatus, byPriority);
    }

    @Transactional(readOnly = true)
    public List<TaskHistoryResponse> history(UUID projectId, UUID taskId) {
        projectSecurity.requireMembership(projectId);

        getTaskOrThrow(projectId, taskId);

        return historyRepository.findByTaskIdOrderByChangedAtDesc(taskId).stream()
                .map(TaskHistoryResponse::from)
                .toList();
    }

    private void validateWipLimit(UUID assigneeId, UUID projectId) {
        long inProgress = taskRepository.countByAssigneeIdAndProjectIdAndStatus(assigneeId, projectId, TaskStatus.IN_PROGRESS);

        if (inProgress >= WIP_LIMIT) {
            throw new BusinessRuleException(
                    "Limite WIP atingido: responsável já possui " + WIP_LIMIT + " tarefas em andamento");
        }
    }

    private User resolveAssignee(UUID projectId, UUID assigneeId) {
        if (assigneeId == null) {
            return null;
        }

        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, assigneeId)) {
            throw new BusinessRuleException("Responsável deve ser membro do projeto");
        }

        return userService.getEntityById(assigneeId);
    }

    private void recordChange(Task task, User actor, String field, String oldValue, String newValue) {
        if (Objects.equals(oldValue, newValue)) {
            return;
        }

        historyRepository.save(new TaskHistory(task, actor, field, oldValue, newValue));
    }

    private Project getProjectOrThrow(UUID projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projeto", projectId));
    }

    private Task getTaskOrThrow(UUID projectId, UUID taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Tarefa", taskId));

        if (!task.getProject().getId().equals(projectId)) {
            throw new ResourceNotFoundException("Tarefa", taskId);
        }

        return task;
    }
}
