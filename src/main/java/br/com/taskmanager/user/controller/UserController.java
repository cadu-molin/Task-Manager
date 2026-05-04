package br.com.taskmanager.user.controller;

import br.com.taskmanager.shared.security.SecurityUtils;
import br.com.taskmanager.user.dto.UserResponse;
import br.com.taskmanager.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/user")
@Tag(name = "Usuário", description = "Informações do usuário autenticado")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping()
    @Operation(summary = "Retorna o usuário autenticado")
    public ResponseEntity<UserResponse> getUser() {
        return ResponseEntity.ok(userService.findById(SecurityUtils.getCurrentUserId()));
    }
}
