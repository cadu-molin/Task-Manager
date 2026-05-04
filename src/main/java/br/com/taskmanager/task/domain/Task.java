package br.com.taskmanager.task.domain;

import br.com.taskmanager.project.domain.MemberRole;
import br.com.taskmanager.project.domain.Project;
import br.com.taskmanager.shared.exception.BusinessRuleException;
import br.com.taskmanager.user.domain.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "tasks")
@Getter
@NoArgsConstructor
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private User assignee;

    @Column(name = "deadline")
    private LocalDateTime deadline;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Task(Project project, String title, String description, Priority priority,
                User assignee, LocalDateTime deadline) {
        this.project = project;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.assignee = assignee;
        this.deadline = deadline;
        this.status = TaskStatus.TODO;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public void updateDetails(String title, String description, Priority priority, LocalDateTime deadline) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.deadline = deadline;
    }

    public void changeStatus(TaskStatus newStatus, MemberRole requesterRole) {
        if (this.status == newStatus) {
            return;
        }

        if (this.status == TaskStatus.DONE && newStatus == TaskStatus.TODO) {
            throw new BusinessRuleException("Tarefa concluída só pode voltar para IN_PROGRESS");
        }

        if (this.priority == Priority.CRITICAL
                && newStatus == TaskStatus.DONE
                && requesterRole != MemberRole.ADMIN) {
            throw new BusinessRuleException("Apenas ADMIN do projeto pode concluir tarefas CRITICAL");
        }

        this.status = newStatus;
    }

    public void assignTo(User newAssignee) {
        this.assignee = newAssignee;
    }

}
