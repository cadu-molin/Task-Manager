package br.com.taskmanager.task.controller;

import br.com.taskmanager.task.domain.Priority;
import br.com.taskmanager.task.domain.TaskStatus;
import br.com.taskmanager.task.dto.*;
import br.com.taskmanager.task.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects/{projectId}")
@Tag(name = "Tarefas", description = "Gerenciamento de tarefas de um projeto")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping("/tasks")
    @Operation(summary = "Cria uma nova tarefa no projeto")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Dados para criação da tarefa",
            required = true,
            content = @Content(schema = @Schema(implementation = CreateTaskRequest.class))
    )
    public ResponseEntity<TaskResponse> create(@PathVariable UUID projectId,
                                               @Valid @RequestBody CreateTaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.create(projectId, request));
    }

    @GetMapping("/tasks")
    @Operation(summary = "Lista tarefas com filtros, ordenação e paginação")
    public ResponseEntity<Page<TaskResponse>> list(
            @Parameter(description = "ID do projeto")
            @PathVariable UUID projectId,

            @Parameter(description = "Status da tarefa (TODO, IN_PROGRESS, DONE)")
            @RequestParam(required = false) TaskStatus status,

            @Parameter(description = "Prioridade (LOW, MEDIUM, HIGH, CRITICAL)")
            @RequestParam(required = false) Priority priority,

            @Parameter(description = "ID do responsável")
            @RequestParam(required = false) UUID assigneeId,

            @Parameter(description = "Data inicial (deadline >=)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @Parameter(description = "Data final (deadline <=)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate,

            Pageable pageable) {
        return ResponseEntity.ok(taskService.list(projectId, status, priority, assigneeId,
                startDate, endDate, pageable));
    }

    @GetMapping("/tasks/search")
    @Operation(summary = "Busca textual em título e descrição das tarefas")
    public ResponseEntity<Page<TaskResponse>> search(
            @PathVariable UUID projectId,
            @Parameter(description = "Texto para busca", example = "bug login")
            @RequestParam String q,

            Pageable pageable) {

        return ResponseEntity.ok(taskService.search(projectId, q, pageable));
    }

    @GetMapping("/tasks/{taskId}")
    @Operation(summary = "Busca uma tarefa por ID")
    public ResponseEntity<TaskResponse> findById(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        return ResponseEntity.ok(taskService.findById(projectId, taskId));
    }

    @PutMapping("/tasks/{taskId}")
    @Operation(summary = "Atualiza dados de uma tarefa")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Dados para atualização da tarefa",
            required = true,
            content = @Content(schema = @Schema(implementation = UpdateTaskRequest.class))
    )
    public ResponseEntity<TaskResponse> update(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskRequest request) {

        return ResponseEntity.ok(taskService.update(projectId, taskId, request));
    }

    @PatchMapping("/tasks/{taskId}/status")
    @Operation(summary = "Altera o status de uma tarefa")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Novo status da tarefa",
            required = true,
            content = @Content(schema = @Schema(implementation = ChangeStatusRequest.class))
    )
    public ResponseEntity<TaskResponse> changeStatus(
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @Valid @RequestBody ChangeStatusRequest request) {

        return ResponseEntity.ok(taskService.changeStatus(projectId, taskId, request));
    }

    @DeleteMapping("/tasks/{taskId}")
    @Operation(summary = "Exclui uma tarefa")
    public ResponseEntity<Void> delete(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        taskService.delete(projectId, taskId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tasks/{taskId}/history")
    @Operation(summary = "Histórico de alterações da tarefa")
    public ResponseEntity<List<TaskHistoryResponse>> history(@PathVariable UUID projectId,
                                                             @PathVariable UUID taskId) {
        return ResponseEntity.ok(taskService.history(projectId, taskId));
    }

    @GetMapping("/report")
    @Operation(summary = "Relatório resumido do projeto: contadores por status e prioridade")
    public ResponseEntity<ProjectReportResponse> report(@PathVariable UUID projectId) {
        return ResponseEntity.ok(taskService.report(projectId));
    }
}
