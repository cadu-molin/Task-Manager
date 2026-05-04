package br.com.taskmanager.task.repository;

import br.com.taskmanager.task.domain.Priority;
import br.com.taskmanager.task.domain.Task;
import br.com.taskmanager.task.domain.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    long countByAssigneeIdAndProjectIdAndStatus(UUID assigneeId, UUID projectId, TaskStatus status);

    @Query("""
        SELECT t FROM Task t
        WHERE t.project.id = :projectId
          AND (:status IS NULL OR t.status = :status)
          AND (:priority IS NULL OR t.priority = :priority)
          AND (:assigneeId IS NULL OR t.assignee.id = :assigneeId)
          AND t.deadline BETWEEN COALESCE(:startDate, t.deadline) AND COALESCE(:endDate, t.deadline)
        """)
    Page<Task> findWithFilters(UUID projectId,
                               TaskStatus status,
                               Priority priority,
                               UUID assigneeId,
                               LocalDateTime startDate,
                               LocalDateTime endDate,
                               Pageable pageable);

    @Query("""
        SELECT t FROM Task t
        WHERE t.project.id = :projectId
          AND (LOWER(t.title) LIKE LOWER(CONCAT('%', :query, '%'))
               OR LOWER(t.description) LIKE LOWER(CONCAT('%', :query, '%')))
        """)
    Page<Task> search(UUID projectId,
                      String query,
                      Pageable pageable);

    @Query("""
        SELECT t.status AS key, COUNT(t) AS value
        FROM Task t
        WHERE t.project.id = :projectId
        GROUP BY t.status
        """)
    List<StatusCount> countByStatusForProject(UUID projectId);

    @Query("""
        SELECT t.priority AS key, COUNT(t) AS value
        FROM Task t
        WHERE t.project.id = :projectId
        GROUP BY t.priority
        """)
    List<PriorityCount> countByPriorityForProject(UUID projectId);

    interface StatusCount {
        TaskStatus getKey();
        Long getValue();
    }

    interface PriorityCount {
        Priority getKey();
        Long getValue();
    }
}
