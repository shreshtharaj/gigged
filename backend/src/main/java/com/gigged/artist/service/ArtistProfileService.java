package com.gigged.artist.service;

import com.gigged.artist.api.ArtistDtos;
import com.gigged.artist.model.ArtistProfile;
import com.gigged.artist.repository.ArtistProfileRepository;
import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ArtistProfileService {
    private final ArtistProfileRepository profileRepository;

    public ArtistProfileService(ArtistProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public ArtistDtos.ProfileResponse saveMyProfile(UserAccount owner, ArtistDtos.ProfileRequest request) {
        if (owner.getRole() != Role.ARTIST) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only artist accounts can manage artist profiles.");
        }

        List<String> sampleLinks = normalizeLinks(request.sampleLinks());
        ArtistProfile profile = profileRepository.findByOwnerId(owner.getId())
                .orElseGet(() -> new ArtistProfile(owner));
        String username = request.username().trim().toLowerCase(Locale.ROOT);
        profileRepository.findByUsernameIgnoreCase(username)
                .filter(existing -> !existing.getId().equals(profile.getId()))
                .ifPresent(existing -> {
                    throw new ApiException(HttpStatus.CONFLICT, "USERNAME_TAKEN", "That username is already in use.");
                });

        profile.updateDetails(
                username,
                request.displayName().trim(),
                request.category().trim(),
                request.city().trim(),
                request.bio().trim(),
                request.startingPricePaise(),
                normalizeList(request.genres()),
                normalizeList(request.instruments()),
                normalizeList(request.rolesSeeking()),
                normalizeList(request.preferredStyles()),
                sampleLinks,
                normalizeDates(request.availableDates()),
                request.openToCollaboration(),
                normalizeOptional(request.collaborationCity()),
                request.travelRadiusKm(),
                normalizeOptional(request.collaborationNote())
        );

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public ArtistDtos.ProfileResponse getMyProfile(UserAccount owner) {
        return profileRepository.findByOwnerId(owner.getId())
                .map(ArtistProfileService::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Create your artist profile to continue."));
    }

    @Transactional(readOnly = true)
    public PageResponse<ArtistDtos.ProfileResponse> search(
            ArtistDtos.SearchFilters filters,
            int page,
            int size
    ) {
        validateSearchFilters(filters);
        Specification<ArtistProfile> specification = (root, query, criteriaBuilder) ->
                criteriaBuilder.isFalse(root.get("hidden"));
        if (filters.collaboratorsOnly()) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.isTrue(root.get("openToCollaboration")));
        }
        specification = specification
                .and(contains("username", filters.username()))
                .and(contains("category", filters.category()))
                .and(contains("city", filters.city()))
                .and(priceAtLeast(filters.minPricePaise()))
                .and(priceAtMost(filters.maxPricePaise()))
                .and(containsElement("genres", filters.genre()))
                .and(containsElement("instruments", filters.instrument()))
                .and(containsElement("preferredStyles", filters.style()))
                .and(containsElement("rolesSeeking", filters.roleSeeking()))
                .and(hasAvailableDate(filters.availableDate()));

        Page<ArtistProfile> profiles = profileRepository.findAll(
                specification,
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "displayName"))
        );
        return PageResponse.from(profiles, ArtistProfileService::toResponse);
    }

    @Transactional(readOnly = true)
    public ArtistDtos.ProfileResponse getPublicProfile(UUID profileId) {
        return profileRepository.findOne(hasId(profileId))
                .filter(profile -> !profile.isHidden())
                .map(ArtistProfileService::toResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Artist profile was not found."));
    }

    private static Specification<ArtistProfile> hasId(UUID profileId) {
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("id"), profileId);
    }

    private static Specification<ArtistProfile> contains(String field, String value) {
        if (value == null || value.isBlank()) return noFilter();
        return (root, query, criteriaBuilder) -> criteriaBuilder.like(
                criteriaBuilder.lower(root.get(field)), containsPattern(value));
    }

    private static Specification<ArtistProfile> containsElement(String field, String value) {
        if (value == null || value.isBlank()) return noFilter();
        return (root, query, criteriaBuilder) -> {
            query.distinct(true);
            return criteriaBuilder.like(
                    criteriaBuilder.lower(root.join(field)),
                    containsPattern(value)
            );
        };
    }

    private static Specification<ArtistProfile> priceAtLeast(Long value) {
        if (value == null) return noFilter();
        return (root, query, criteriaBuilder) -> criteriaBuilder.greaterThanOrEqualTo(
                root.get("startingPricePaise"), value);
    }

    private static Specification<ArtistProfile> priceAtMost(Long value) {
        if (value == null) return noFilter();
        return (root, query, criteriaBuilder) -> criteriaBuilder.or(
                criteriaBuilder.isNull(root.get("startingPricePaise")),
                criteriaBuilder.lessThanOrEqualTo(root.get("startingPricePaise"), value)
        );
    }

    private static Specification<ArtistProfile> hasAvailableDate(LocalDate value) {
        if (value == null) return noFilter();
        return (root, query, criteriaBuilder) -> {
            query.distinct(true);
            return criteriaBuilder.equal(root.join("availableDates"), value);
        };
    }

    private static String containsPattern(String value) {
        return "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    }

    private static Specification<ArtistProfile> noFilter() {
        return (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
    }

    private static List<String> normalizeList(List<String> values) {
        if (values == null) return List.of();
        return values.stream()
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList();
    }

    private static List<LocalDate> normalizeDates(List<LocalDate> dates) {
        if (dates == null) return List.of();
        return dates.stream().filter(date -> !date.isBefore(LocalDate.now())).distinct().sorted().toList();
    }

    private static List<String> normalizeLinks(List<String> values) {
        List<String> links = normalizeList(values);
        List<String> validated = new ArrayList<>(links.size());
        for (String link : links) {
            try {
                URI uri = URI.create(link);
                String scheme = uri.getScheme();
                if (uri.getHost() == null || scheme == null || !(scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("http"))) {
                    throw new IllegalArgumentException();
                }
                validated.add(uri.toASCIIString());
            } catch (IllegalArgumentException exception) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SAMPLE_LINK", "Sample links must be valid HTTP or HTTPS URLs.");
            }
        }
        return validated;
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validateSearchFilters(ArtistDtos.SearchFilters filters) {
        if (filters.minPricePaise() != null && filters.maxPricePaise() != null
                && filters.minPricePaise() > filters.maxPricePaise()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PRICE_RANGE", "Minimum price cannot exceed maximum price.");
        }
    }

    public static ArtistDtos.ProfileResponse toResponse(ArtistProfile profile) {
        boolean showCollaboration = profile.isOpenToCollaboration();
        return new ArtistDtos.ProfileResponse(
                profile.getId(),
                profile.getUsername(),
                profile.getDisplayName(),
                profile.getOwner().getProfileImageUrl(),
                profile.getCategory(),
                profile.getCity(),
                profile.getBio(),
                profile.getStartingPricePaise(),
                profile.getGenres(),
                profile.getInstruments(),
                showCollaboration ? profile.getRolesSeeking() : List.of(),
                showCollaboration ? profile.getPreferredStyles() : List.of(),
                profile.getSampleLinks(),
                showCollaboration ? profile.getAvailableDates() : List.of(),
                showCollaboration,
                showCollaboration ? profile.getCollaborationCity() : null,
                showCollaboration ? profile.getTravelRadiusKm() : null,
                showCollaboration ? profile.getCollaborationNote() : null,
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}