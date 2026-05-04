package br.com.taskmanager.user.dto;

public record LoginResponse(
    String accessToken,
    String tokenType,
    long expiresIn
) {
}
