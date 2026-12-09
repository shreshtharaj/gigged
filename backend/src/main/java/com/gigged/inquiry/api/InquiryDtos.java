package com.gigged.inquiry.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class InquiryDtos {
    private InquiryDtos() {
    }

    public record StartRequest(
            @NotNull UUID artistProfileId,
            UUID gigId,
            @NotBlank @Size(max = 2000) String firstMessage
    ) {
    }

    public record MessageRequest(
            @NotBlank @Size(max = 2000) String body
    ) {
    }

    public record ConversationResponse(
            UUID id,
            UUID hostId,
            String hostName,
            String hostProfileImageUrl,
            UUID artistProfileId,
            String artistDisplayName,
            String artistProfileImageUrl,
            UUID applicationId,
            UUID gigId,
            String gigTitle,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record MessageResponse(
            UUID id,
            UUID senderId,
            String senderName,
            String body,
            Instant sentAt
    ) {
    }
}
