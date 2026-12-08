package com.gigged.identity.auth;

import com.gigged.identity.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank String role
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password
    ) {
    }

    public record UserResponse(UUID id, String name, String email, Role role, Instant createdAt, String profileImageUrl) {
    }

    public record AuthResponse(String accessToken, String tokenType, UserResponse user) {
    }

    public record DashboardResponse(String message, Role role) {
    }
}