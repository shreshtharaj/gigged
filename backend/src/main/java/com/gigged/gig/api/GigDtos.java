package com.gigged.gig.api;

import com.gigged.gig.model.GigApplicationStatus;
import com.gigged.gig.model.GigStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class GigDtos {
    private GigDtos() {
    }

    public record GigRequest(
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 100) String eventType,
            @NotBlank @Size(max = 80) String category,
            @NotNull LocalDate eventDate,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 3000) String description,
            @PositiveOrZero Long budgetMinPaise,
            @PositiveOrZero Long budgetMaxPaise
    ) {
    }

    public record GigResponse(
            UUID id,
            UUID hostId,
            String title,
            String eventType,
            String category,
            LocalDate eventDate,
            String city,
            String description,
            Long budgetMinPaise,
            Long budgetMaxPaise,
            GigStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record GigApplicationRequest(
            @PositiveOrZero Long quotedPricePaise,
            @Size(max = 1500) String note
    ) {
    }

    public record GigApplicationResponse(
            UUID id,
            GigResponse gig,
            UUID artistProfileId,
            String artistDisplayName,
            Long quotedPricePaise,
            String note,
            GigApplicationStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record SearchFilters(
            String category,
            String city,
            LocalDate eventDate,
            LocalDate eventDateFrom,
            LocalDate eventDateTo,
            Long budgetMinPaise,
            Long budgetMaxPaise
    ) {
    }
}
