package com.gigged.artist.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ArtistDtos {
    private ArtistDtos() {
    }

    public record ProfileRequest(
            @NotBlank @Size(min = 3, max = 30) @Pattern(regexp = "^[a-zA-Z0-9](?:[a-zA-Z0-9._]{1,28}[a-zA-Z0-9])$")
            String username,
            @NotBlank @Size(max = 100) String displayName,
            @NotBlank @Size(max = 80) String category,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 1500) String bio,
            @PositiveOrZero Long startingPricePaise,
            @Size(max = 20) List<@NotBlank @Size(max = 80) String> genres,
            @Size(max = 20) List<@NotBlank @Size(max = 80) String> instruments,
            @Size(max = 20) List<@NotBlank @Size(max = 80) String> rolesSeeking,
            @Size(max = 20) List<@NotBlank @Size(max = 80) String> preferredStyles,
            @Size(max = 10) List<@NotBlank @Size(max = 500) String> sampleLinks,
            @Size(max = 30) List<@NotNull LocalDate> availableDates,
            boolean openToCollaboration,
            @Size(max = 100) String collaborationCity,
            @PositiveOrZero @Max(1000) Integer travelRadiusKm,
            @Size(max = 500) String collaborationNote
    ) {
    }

    public record ProfileResponse(
            UUID id,
            String username,
            String displayName,
            String profileImageUrl,
            String category,
            String city,
            String bio,
            Long startingPricePaise,
            List<String> genres,
            List<String> instruments,
            List<String> rolesSeeking,
            List<String> preferredStyles,
            List<String> sampleLinks,
            List<LocalDate> availableDates,
            boolean openToCollaboration,
            String collaborationCity,
            Integer travelRadiusKm,
            String collaborationNote,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record BioGenerationRequest(
            @NotBlank @Size(max = 100) String displayName,
            @NotBlank @Size(max = 80) String category,
            @NotBlank @Size(max = 100) String city,
            @Size(max = 20) List<@Size(max = 80) String> genres,
            @Size(max = 20) List<@Size(max = 80) String> instruments
    ) {
    }

    public record BioGenerationResponse(String bio) {
    }

    public record SearchFilters(
            boolean collaboratorsOnly,
            String username,
            String category,
            String city,
            String genre,
            String instrument,
            String style,
            String roleSeeking,
            Long minPricePaise,
            Long maxPricePaise,
            LocalDate availableDate
    ) {
    }
}