package com.gigged.identity.auth;

import com.gigged.identity.model.Role;
import com.gigged.identity.model.OtpChallenge;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @Size(max = 16) String phoneNumber,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank String role,
            @NotBlank String channel
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password
    ) {
    }

    public record OtpRequest(
            @NotBlank String channel,
            @NotBlank @Size(max = 254) String identifier
    ) {
    }

    public record OtpVerifyRequest(
            @NotNull java.util.UUID verificationId,
            @NotBlank @Pattern(regexp = "^[0-9]{6}$") String code
    ) {
    }

    public record OtpChallengeResponse(
            String verificationId,
            OtpChallenge.Channel channel,
            String destination,
            OtpChallenge.Purpose purpose
    ) {
    }

    public record UserResponse(UUID id, String name, String email, Role role, Instant createdAt, String profileImageUrl) {
    }

    public record AuthResponse(String accessToken, String tokenType, UserResponse user) {
    }

    public record DashboardResponse(String message, Role role) {
    }
}