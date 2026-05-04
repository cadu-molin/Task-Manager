package br.com.taskmanager.taskmanager.task.domain;

import br.com.taskmanager.project.domain.MemberRole;
import br.com.taskmanager.project.domain.Project;
import br.com.taskmanager.shared.exception.BusinessRuleException;
import br.com.taskmanager.task.domain.Priority;
import br.com.taskmanager.task.domain.Task;
import br.com.taskmanager.task.domain.TaskStatus;
import br.com.taskmanager.user.domain.SystemRole;
import br.com.taskmanager.user.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TaskTest {

    private Task task;

    @BeforeEach
    void setUp() {
        User owner = new User("Owner", "owner@test.com", "hash", SystemRole.USER);
        Project project = new Project("Projeto", "desc", owner);
        task = new Task(project, "Tarefa", "desc", Priority.MEDIUM, owner, LocalDateTime.now().plusDays(1));
    }

    @Test
    @DisplayName("Nova tarefa começa com status TODO")
    void newTaskStartsAsTodo() {
        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    @DisplayName("DONE não pode voltar para TODO")
    void doneCannotGoBackToTodo() {
        task.changeStatus(TaskStatus.IN_PROGRESS, MemberRole.MEMBER);
        task.changeStatus(TaskStatus.DONE, MemberRole.MEMBER);

        assertThatThrownBy(() -> task.changeStatus(TaskStatus.TODO, MemberRole.MEMBER))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("só pode voltar para IN_PROGRESS");
    }

    @Test
    @DisplayName("DONE pode voltar para IN_PROGRESS")
    void doneCanGoBackToInProgress() {
        task.changeStatus(TaskStatus.IN_PROGRESS, MemberRole.MEMBER);
        task.changeStatus(TaskStatus.DONE, MemberRole.MEMBER);
        task.changeStatus(TaskStatus.IN_PROGRESS, MemberRole.MEMBER);

        assertThat(task.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("Tarefa CRITICAL não pode ser concluída por MEMBER")
    void criticalTaskCannotBeClosedByMember() {
        User owner = new User("Owner", "o@test.com", "hash", SystemRole.USER);
        Project project = new Project("P", "d", owner);
        Task critical = new Task(project, "T", "d", Priority.CRITICAL, owner, null);

        critical.changeStatus(TaskStatus.IN_PROGRESS, MemberRole.MEMBER);

        assertThatThrownBy(() -> critical.changeStatus(TaskStatus.DONE, MemberRole.MEMBER))
            .isInstanceOf(BusinessRuleException.class)
            .hasMessageContaining("Apenas ADMIN");
    }

    @Test
    @DisplayName("Tarefa CRITICAL pode ser concluída por ADMIN")
    void criticalTaskCanBeClosedByAdmin() {
        User owner = new User("Owner", "o@test.com", "hash", SystemRole.USER);
        Project project = new Project("P", "d", owner);
        Task critical = new Task(project, "T", "d", Priority.CRITICAL, owner, null);

        critical.changeStatus(TaskStatus.IN_PROGRESS, MemberRole.ADMIN);
        critical.changeStatus(TaskStatus.DONE, MemberRole.ADMIN);

        assertThat(critical.getStatus()).isEqualTo(TaskStatus.DONE);
    }

    @Test
    @DisplayName("Mudança para o mesmo status é no-op")
    void sameStatusIsNoOp() {
        task.changeStatus(TaskStatus.TODO, MemberRole.MEMBER);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
    }
}
