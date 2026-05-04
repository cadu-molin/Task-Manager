package br.com.taskmanager.user.dto;

import br.com.taskmanager.user.domain.SystemRole;
import br.com.taskmanager.user.domain.User;

import java.util.UUID;

public record UserResponse(
    UUID id,
    String name,
    String email,
    SystemRole role
) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
