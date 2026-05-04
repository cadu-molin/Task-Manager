package br.com.taskmanager.shared.security;

import java.util.UUID;

public record AuthenticatedUser(UUID id, String email, String role) {
}
