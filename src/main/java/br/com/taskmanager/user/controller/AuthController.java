package br.com.taskmanager.user.controller;

import br.com.taskmanager.user.dto.LoginRequest;
import br.com.taskmanager.user.dto.LoginResponse;
import br.com.taskmanager.user.dto.RegisterRequest;
import br.com.taskmanager.user.dto.UserResponse;
import br.com.taskmanager.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticação", description = "Registro e login de usuários")
@SecurityRequirements
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    @Operation(summary = "Registra um novo usuário")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Dados necessários para registro do usuário", required = true,
            content = @Content( schema=@Schema(implementation = RegisterRequest.class ) ) )
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse response = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @Operation(summary = "Autentica um usuário e retorna o token JWT")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Credenciais do usuário", required = true,
            content = @Content( schema=@Schema(implementation = LoginRequest.class ) ) )
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }
}
