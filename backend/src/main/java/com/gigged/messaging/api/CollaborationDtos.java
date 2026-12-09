package com.gigged.messaging.api;

import com.gigged.messaging.model.CollaborationPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class CollaborationDtos {
    private CollaborationDtos() {
    }

    public record StartConversationRequest(
            @NotNull UUID recipientProfileId,
            @NotNull CollaborationPurpose purpose,
            @NotBlank @Size(max = 2000) String firstMessage,
            @Size(max = 80) String roleSought,
            @Size(max = 80) String preferredStyle,
            LocalDate proposedDate,
            @Size(max = 100) String city
    ) {
    }

    public record MessageRequest(@NotBlank @Size(max = 2000) String body) {
    }

    public record ConversationResponse(
            UUID id,
            UUID participantProfileId,
            String participantDisplayName,
            String participantCity,
            String participantProfileImageUrl,
            CollaborationPurpose purpose,
            String roleSought,
            String preferredStyle,
            LocalDate proposedDate,
            String city,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record MessageResponse(UUID id, UUID senderId, String senderName, String body, Instant sentAt) {
    }
}