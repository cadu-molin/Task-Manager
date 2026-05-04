package br.com.taskmanager.taskmanager.task.service;

import br.com.taskmanager.project.domain.Project;
import br.com.taskmanager.project.repository.ProjectMemberRepository;
import br.com.taskmanager.project.repository.ProjectRepository;
import br.com.taskmanager.project.service.ProjectSecurityService;
import br.com.taskmanager.shared.exception.BusinessRuleException;
import br.com.taskmanager.shared.security.AuthenticatedUser;
import br.com.taskmanager.task.domain.Priority;
import br.com.taskmanager.task.domain.Task;
import br.com.taskmanager.task.domain.TaskStatus;
import br.com.taskmanager.task.dto.CreateTaskRequest;
import br.com.taskmanager.task.repository.TaskHistoryRepository;
import br.com.taskmanager.task.repository.TaskRepository;
import br.com.taskmanager.task.service.TaskService;
import br.com.taskmanager.user.domain.SystemRole;
import br.com.taskmanager.user.domain.User;
import br.com.taskmanager.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    TaskRepository taskRepository;
    @Mock
    TaskHistoryRepository historyRepository;
    @Mock
    ProjectRepository projectRepository;
    @Mock
    ProjectMemberRepository projectMemberRepository;
    @Mock
    ProjectSecurityService projectSecurity;
    @Mock
    UserService userService;

    @InjectMocks
    TaskService taskService;

    private UUID projectId;
    private UUID assigneeId;
    private User assignee;
    private Project project;

    @BeforeEach
    void setUp() {
        projectId = UUID.randomUUID();
        assigneeId = UUID.randomUUID();

        User currentUser = new User("Current", "current@test.com", "hash", SystemRole.USER);
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(
                new AuthenticatedUser(UUID.randomUUID(), "current@test.com", "USER"),
                null));

        assignee = new User("Assignee", "assignee@test.com", "hash", SystemRole.USER);
        project = new Project("P", "d", currentUser);

        lenient().when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        lenient().when(userService.getEntityById(assigneeId)).thenReturn(assignee);
        lenient().when(projectMemberRepository.existsByProjectIdAndUserId(projectId, assigneeId)).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Criação falha quando WIP limit atingido")
    void createFailsWhenWipLimitReached() {
        when(taskRepository.countByAssigneeIdAndProjectIdAndStatus(
            any(UUID.class), eq(projectId), eq(TaskStatus.IN_PROGRESS))).thenReturn(5L);

        CreateTaskRequest request = new CreateTaskRequest(
            "Nova tarefa", "desc", Priority.MEDIUM, assigneeId, null);

        assertThatThrownBy(() -> taskService.create(projectId, request))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("Limite WIP");
    }

    @Test
    @DisplayName("Criação falha quando responsável não é membro do projeto")
    void createFailsWhenAssigneeNotMember() {
        when(projectMemberRepository.existsByProjectIdAndUserId(projectId, assigneeId)).thenReturn(false);

        CreateTaskRequest request = new CreateTaskRequest(
            "Nova tarefa", "desc", Priority.MEDIUM, assigneeId, null);

        assertThatThrownBy(() -> taskService.create(projectId, request))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("membro do projeto");
    }

    @Test
    @DisplayName("Criação sem responsável não valida WIP nem membership")
    void createWithoutAssigneeSkipsWipCheck() {
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateTaskRequest request = new CreateTaskRequest(
            "Nova tarefa", "desc", Priority.LOW, null, null);

        taskService.create(projectId, request);
    }
}
