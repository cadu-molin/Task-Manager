package br.com.taskmanager.project.controller;

import br.com.taskmanager.project.dto.*;
import br.com.taskmanager.project.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
@Tag(name = "Projetos", description = "Gerenciamento de projetos e membros")
@RequiredArgsConstructor
public class ProjectController {

    private final ProjectService projectService;

    @PostMapping
    @Operation(summary = "Cria um novo projeto (criador vira ADMIN)")@io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Dados para criação do projeto",
            required = true,
            content = @Content(schema = @Schema(implementation = CreateProjectRequest.class))
    )
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody CreateProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.create(request));
    }

    @GetMapping
    @Operation(summary = "Lista projetos do usuário autenticado (paginado)")
    public ResponseEntity<Page<ProjectResponse>> list(Pageable pageable) {
        return ResponseEntity.ok(projectService.listMyProjects(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um projeto por ID")
    public ResponseEntity<ProjectResponse> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(projectService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um projeto (apenas ADMIN do projeto)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Dados para atualização do projeto",
            required = true,
            content = @Content(schema = @Schema(implementation = UpdateProjectRequest.class))
    )
    public ResponseEntity<ProjectResponse> update(@PathVariable UUID id,
                                                  @Valid @RequestBody UpdateProjectRequest request) {
        return ResponseEntity.ok(projectService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui um projeto (apenas o dono)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        projectService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/members")
    @Operation(summary = "Adiciona um membro ao projeto (apenas ADMIN)")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Dados do membro a ser adicionado",
            required = true,
            content = @Content(schema = @Schema(implementation = AddMemberRequest.class))
    )
    public ResponseEntity<MemberResponse> addMember(@PathVariable UUID id,
                                                    @Valid @RequestBody AddMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.addMember(id, request));
    }

    @DeleteMapping("/{id}/members/{userId}")
    @Operation(summary = "Remove um membro do projeto (apenas ADMIN)")
    public ResponseEntity<Void> removeMember(@PathVariable UUID id, @PathVariable UUID userId) {
        projectService.removeMember(id, userId);
        return ResponseEntity.noContent().build();
    }
}
