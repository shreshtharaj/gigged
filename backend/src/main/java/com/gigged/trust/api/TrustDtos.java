package com.gigged.trust.api;

import com.gigged.trust.model.ReportStatus;
import com.gigged.trust.model.ReportTargetType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class TrustDtos {
    private TrustDtos() {
    }

    public record ReviewRequest(
            @Min(1) @Max(5) int rating,
            @Size(max = 1500) String comment
    ) {
    }

    public record ReviewResponse(
            UUID id,
            UUID bookingId,
            UUID artistProfileId,
            int rating,
            String comment,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record ReviewSummary(
            long reviewCount,
            double averageRating,
            java.util.List<ReviewResponse> reviews
    ) {
    }

    public record ReportRequest(
            @NotNull ReportTargetType targetType,
            @NotNull UUID targetId,
            @NotBlank @Size(max = 1000) String reason
    ) {
    }

    public record ResolveReportRequest(
            @NotNull ReportStatus status,
            @Size(max = 1000) String resolutionNote,
            boolean hideContent
    ) {
    }

    public record ReportResponse(
            UUID id,
            UUID reporterId,
            ReportTargetType targetType,
            UUID targetId,
            String reason,
            ReportStatus status,
            String resolutionNote,
            UUID resolvedById,
            Instant resolvedAt,
            Instant createdAt
    ) {
    }
}
