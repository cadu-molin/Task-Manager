package br.com.taskmanager.task.repository;

import br.com.taskmanager.task.domain.TaskHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TaskHistoryRepository extends JpaRepository<TaskHistory, UUID> {

    List<TaskHistory> findByTaskIdOrderByChangedAtDesc(UUID taskId);
}
