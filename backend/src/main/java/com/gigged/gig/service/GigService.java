package com.gigged.gig.service;

import com.gigged.artist.model.ArtistProfile;
import com.gigged.artist.repository.ArtistProfileRepository;
import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.booking.service.BookingService;
import com.gigged.gig.api.GigDtos;
import com.gigged.gig.model.Gig;
import com.gigged.gig.model.GigApplication;
import com.gigged.gig.model.GigApplicationStatus;
import com.gigged.gig.model.GigStatus;
import com.gigged.gig.repository.GigApplicationRepository;
import com.gigged.gig.repository.GigRepository;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class GigService {
    private final GigRepository gigRepository;
    private final GigApplicationRepository applicationRepository;
    private final ArtistProfileRepository profileRepository;
    private final BookingService bookingService;

    public GigService(
            GigRepository gigRepository,
            GigApplicationRepository applicationRepository,
            ArtistProfileRepository profileRepository,
            BookingService bookingService
    ) {
        this.gigRepository = gigRepository;
        this.applicationRepository = applicationRepository;
        this.profileRepository = profileRepository;
        this.bookingService = bookingService;
    }

    @Transactional
    public GigDtos.GigResponse create(UserAccount host, GigDtos.GigRequest request) {
        requireRole(host, Role.HOST);
        Gig gig = new Gig(host);
        applyDetails(gig, request);
        return toGigResponse(gigRepository.save(gig));
    }

    @Transactional
    public GigDtos.GigResponse update(UUID gigId, UserAccount host, GigDtos.GigRequest request) {
        requireRole(host, Role.HOST);
        Gig gig = findGig(gigId);
        requireOwner(gig, host);
        if (gig.getStatus() != GigStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "GIG_NOT_OPEN", "Closed or filled gigs cannot be edited.");
        }
        applyDetails(gig, request);
        return toGigResponse(gigRepository.save(gig));
    }

    @Transactional
    public GigDtos.GigResponse close(UUID gigId, UserAccount host) {
        requireRole(host, Role.HOST);
        Gig gig = findGig(gigId);
        requireOwner(gig, host);
        gig.close();
        return toGigResponse(gigRepository.save(gig));
    }

    @Transactional(readOnly = true)
    public List<GigDtos.GigResponse> myGigs(UserAccount host) {
        requireRole(host, Role.HOST);
        return gigRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .filter(gig -> gig.getHost().getId().equals(host.getId()))
                .map(GigService::toGigResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GigDtos.GigResponse getPublicGig(UUID gigId) {
        Gig gig = findGig(gigId);
        if (gig.isHidden() || gig.getStatus() != GigStatus.OPEN || gig.getEventDate().isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "GIG_NOT_FOUND", "Gig was not found.");
        }
        return toGigResponse(gig);
    }

    @Transactional(readOnly = true)
    public PageResponse<GigDtos.GigResponse> search(
            GigDtos.SearchFilters filters,
            int page,
            int size
    ) {
        validateSearch(filters);
        Specification<Gig> specification = (root, query, criteriaBuilder) ->
                criteriaBuilder.and(
                        criteriaBuilder.equal(root.get("status"), GigStatus.OPEN),
                        criteriaBuilder.isFalse(root.get("hidden")),
                        criteriaBuilder.greaterThanOrEqualTo(root.get("eventDate"), LocalDate.now())
                );
        specification = specification
                .and(contains("category", filters.category()))
                .and(contains("city", filters.city()))
                .and(exactDate(filters.eventDate()))
                .and(dateAtLeast(filters.eventDateFrom()))
                .and(dateAtMost(filters.eventDateTo()))
                .and(budgetAtLeast(filters.budgetMinPaise()))
                .and(budgetAtMost(filters.budgetMaxPaise()));

        Page<Gig> gigs = gigRepository.findAll(
                specification,
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "eventDate"))
        );
        return PageResponse.from(gigs, GigService::toGigResponse);
    }

    @Transactional
    public GigDtos.GigApplicationResponse apply(
            UUID gigId,
            UserAccount artist,
            GigDtos.GigApplicationRequest request
    ) {
        requireRole(artist, Role.ARTIST);
        Gig gig = findGig(gigId);
        if (gig.getStatus() != GigStatus.OPEN || gig.getEventDate().isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "GIG_NOT_OPEN", "This gig is not open for applications.");
        }
        ArtistProfile profile = profileRepository.findByOwnerId(artist.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "PROFILE_NOT_FOUND", "Create an artist profile before applying."));

        boolean duplicate = applicationRepository.findByGigIdAndArtistProfileOwnerIdAndStatus(
                gigId, artist.getId(), GigApplicationStatus.PENDING).isPresent();
        if (duplicate) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_APPLICATION", "You already have an active application for this gig.");
        }

        GigApplication application = new GigApplication(
                gig,
                profile,
                request.quotedPricePaise(),
                normalizeOptional(request.note())
        );
        return toApplicationResponse(applicationRepository.save(application));
    }

    @Transactional
    public void withdraw(UUID gigId, UUID applicationId, UserAccount artist) {
        requireRole(artist, Role.ARTIST);
        GigApplication application = findApplication(applicationId);
        if (!application.getGig().getId().equals(gigId)
                || !application.getArtistProfile().getOwner().getId().equals(artist.getId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found.");
        }
        if (application.getStatus() != GigApplicationStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "APPLICATION_ALREADY_REVIEWED", "Applications can only be withdrawn before host review.");
        }
        application.setStatus(GigApplicationStatus.WITHDRAWN);
        applicationRepository.save(application);
    }

    @Transactional(readOnly = true)
    public List<GigDtos.GigApplicationResponse> applicants(UUID gigId, UserAccount host) {
        requireRole(host, Role.HOST);
        Gig gig = findGig(gigId);
        requireOwner(gig, host);
        return applicationRepository.findByGigIdOrderByCreatedAtAsc(gigId).stream()
                .map(GigService::toApplicationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GigDtos.GigApplicationResponse> myApplications(UserAccount artist) {
        requireRole(artist, Role.ARTIST);
        return applicationRepository.findByArtistProfileOwnerIdOrderByCreatedAtDesc(artist.getId()).stream()
                .map(GigService::toApplicationResponse)
                .toList();
    }

    @Transactional
    public GigDtos.GigApplicationResponse decideApplication(
            UUID gigId,
            UUID applicationId,
            UserAccount host,
            GigApplicationStatus decision
    ) {
        requireRole(host, Role.HOST);
        Gig gig = gigRepository.findWithLockById(gigId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GIG_NOT_FOUND", "Gig was not found."));
        requireOwner(gig, host);
        GigApplication application = applicationRepository.findWithLockById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found."));
        if (!application.getGig().getId().equals(gigId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found.");
        }
        if (application.getStatus() != GigApplicationStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "APPLICATION_ALREADY_REVIEWED", "This application has already been reviewed.");
        }
        if (decision != GigApplicationStatus.ACCEPTED && decision != GigApplicationStatus.DECLINED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DECISION", "Decision must be ACCEPTED or DECLINED.");
        }
        if (decision == GigApplicationStatus.ACCEPTED && gig.getStatus() != GigStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "GIG_NOT_OPEN", "This gig already has an accepted applicant or is closed.");
        }
        application.setStatus(decision);
        if (decision == GigApplicationStatus.ACCEPTED) {
            gig.fill();
        }
        GigApplication saved = applicationRepository.save(application);
        if (decision == GigApplicationStatus.ACCEPTED) {
            bookingService.createFromAcceptedApplication(saved);
        }
        return toApplicationResponse(saved);
    }

    private void applyDetails(Gig gig, GigDtos.GigRequest request) {
        if (request.eventDate().isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_EVENT_DATE", "Gig event date must be in the future.");
        }
        if (request.budgetMinPaise() != null && request.budgetMaxPaise() != null
                && request.budgetMinPaise() > request.budgetMaxPaise()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BUDGET_RANGE", "Minimum budget cannot exceed maximum budget.");
        }
        if (request.responseDeadline() != null
                && (request.responseDeadline().isBefore(LocalDate.now())
                || request.responseDeadline().isAfter(request.eventDate()))) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_RESPONSE_DEADLINE",
                    "Response deadline must be today or later and cannot be after the event date."
            );
        }
        gig.updateDetails(
                request.title().trim(),
                request.eventType().trim(),
                request.category().trim(),
                request.eventDate(),
                request.city().trim(),
                request.description().trim(),
                request.performanceDurationMinutes(),
                normalizeOptional(request.venueDetails()),
                normalizeOptional(request.equipmentNotes()),
                normalizeOptional(request.paymentTerms()),
                request.responseDeadline(),
                request.budgetMinPaise(),
                request.budgetMaxPaise()
        );
    }

    private Gig findGig(UUID gigId) {
        return gigRepository.findById(gigId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GIG_NOT_FOUND", "Gig was not found."));
    }

    private GigApplication findApplication(UUID applicationId) {
        return applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found."));
    }

    private static void requireRole(UserAccount user, Role role) {
        if (user.getRole() != role) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only " + role.name().toLowerCase(Locale.ROOT) + " accounts can perform this action.");
        }
    }

    private static void requireOwner(Gig gig, UserAccount host) {
        if (!gig.getHost().getId().equals(host.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_GIG_OWNER", "Only the gig host can manage this gig.");
        }
    }

    private void validateSearch(GigDtos.SearchFilters filters) {
        if (filters.eventDateFrom() != null && filters.eventDateTo() != null
                && filters.eventDateFrom().isAfter(filters.eventDateTo())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "Start date cannot be after end date.");
        }
        if (filters.budgetMinPaise() != null && filters.budgetMaxPaise() != null
                && filters.budgetMinPaise() > filters.budgetMaxPaise()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BUDGET_RANGE", "Minimum budget cannot exceed maximum budget.");
        }
    }

    private static Specification<Gig> contains(String field, String value) {
        if (value == null || value.isBlank()) return (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        return (root, query, criteriaBuilder) -> criteriaBuilder.like(
                criteriaBuilder.lower(root.get(field)), "%" + value.trim().toLowerCase(Locale.ROOT) + "%");
    }

    private static Specification<Gig> exactDate(LocalDate value) {
        if (value == null) return (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("eventDate"), value);
    }

    private static Specification<Gig> dateAtLeast(LocalDate value) {
        if (value == null) return (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        return (root, query, criteriaBuilder) -> criteriaBuilder.greaterThanOrEqualTo(root.get("eventDate"), value);
    }

    private static Specification<Gig> dateAtMost(LocalDate value) {
        if (value == null) return (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        return (root, query, criteriaBuilder) -> criteriaBuilder.lessThanOrEqualTo(root.get("eventDate"), value);
    }

    private static Specification<Gig> budgetAtLeast(Long value) {
        if (value == null) return (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        return (root, query, criteriaBuilder) -> criteriaBuilder.or(
                criteriaBuilder.isNull(root.get("budgetMaxPaise")),
                criteriaBuilder.greaterThanOrEqualTo(root.get("budgetMaxPaise"), value)
        );
    }

    private static Specification<Gig> budgetAtMost(Long value) {
        if (value == null) return (root, query, criteriaBuilder) -> criteriaBuilder.conjunction();
        return (root, query, criteriaBuilder) -> criteriaBuilder.or(
                criteriaBuilder.isNull(root.get("budgetMinPaise")),
                criteriaBuilder.lessThanOrEqualTo(root.get("budgetMinPaise"), value)
        );
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public static GigDtos.GigResponse toGigResponse(Gig gig) {
        return new GigDtos.GigResponse(
                gig.getId(),
                gig.getHost().getId(),
                gig.getTitle(),
                gig.getEventType(),
                gig.getCategory(),
                gig.getEventDate(),
                gig.getCity(),
                gig.getDescription(),
                gig.getPerformanceDurationMinutes(),
                gig.getVenueDetails(),
                gig.getEquipmentNotes(),
                gig.getPaymentTerms(),
                gig.getResponseDeadline(),
                gig.getBudgetMinPaise(),
                gig.getBudgetMaxPaise(),
                gig.getStatus(),
                gig.getCreatedAt(),
                gig.getUpdatedAt()
        );
    }

    private static GigDtos.GigApplicationResponse toApplicationResponse(GigApplication application) {
        ArtistProfile profile = application.getArtistProfile();
        return new GigDtos.GigApplicationResponse(
                application.getId(),
                toGigResponse(application.getGig()),
                profile.getId(),
                profile.getDisplayName(),
                profile.getOwner().getProfileImageUrl(),
                application.getQuotedPricePaise(),
                application.getNote(),
                application.getStatus(),
                application.getCreatedAt(),
                application.getUpdatedAt()
        );
    }
}
