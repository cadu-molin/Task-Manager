package br.com.taskmanager.task.dto;

import br.com.taskmanager.task.domain.Priority;
import br.com.taskmanager.task.domain.TaskStatus;

import java.util.Map;

public record ProjectReportResponse(
    Map<TaskStatus, Long> byStatus,
    Map<Priority, Long> byPriority
) {
}
