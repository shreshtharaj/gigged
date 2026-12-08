package com.gigged.identity.profile;

import com.gigged.identity.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class UserProfileDtos {
    private UserProfileDtos() {
    }

    public record UpdateProfileRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record ProfileResponse(UUID id, String name, String email, Role role, String profileImageUrl) {
    }
}
