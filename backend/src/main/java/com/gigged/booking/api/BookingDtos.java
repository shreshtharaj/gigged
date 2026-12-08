package com.gigged.booking.api;

import com.gigged.booking.model.BookingStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class BookingDtos {
    private BookingDtos() {
    }

    public record Request(
            @NotNull UUID artistProfileId,
            UUID gigId,
            @NotNull LocalDate eventDate,
            @NotBlank @Size(max = 200) String location,
            @PositiveOrZero Long proposedPricePaise
    ) {
    }

    public record StatusRequest(
            @Size(max = 1000) String reason
    ) {
    }

    public record Response(
            UUID id,
            UUID hostId,
            UUID artistProfileId,
            String artistDisplayName,
            UUID gigId,
            LocalDate eventDate,
            String location,
            Long proposedPricePaise,
            String currency,
            BookingStatus status,
            String statusReason,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record AvailabilityResponse(UUID id, LocalDate blockedDate) {
    }
}
