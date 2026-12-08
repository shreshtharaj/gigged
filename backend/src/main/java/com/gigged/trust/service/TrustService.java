package com.gigged.trust.service;

import com.gigged.artist.repository.ArtistProfileRepository;
import com.gigged.booking.model.Booking;
import com.gigged.booking.model.BookingStatus;
import com.gigged.booking.repository.BookingRepository;
import com.gigged.common.error.ApiException;
import com.gigged.gig.repository.GigRepository;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import com.gigged.messaging.repository.ArtistMessageRepository;
import com.gigged.trust.api.TrustDtos;
import com.gigged.trust.model.BookingReview;
import com.gigged.trust.model.ContentReport;
import com.gigged.trust.model.ReportStatus;
import com.gigged.trust.model.ReportTargetType;
import com.gigged.trust.repository.BookingReviewRepository;
import com.gigged.trust.repository.ContentReportRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class TrustService {
    private final BookingReviewRepository reviewRepository;
    private final ContentReportRepository reportRepository;
    private final BookingRepository bookingRepository;
    private final ArtistProfileRepository profileRepository;
    private final GigRepository gigRepository;
    private final ArtistMessageRepository messageRepository;

    public TrustService(
            BookingReviewRepository reviewRepository,
            ContentReportRepository reportRepository,
            BookingRepository bookingRepository,
            ArtistProfileRepository profileRepository,
            GigRepository gigRepository,
            ArtistMessageRepository messageRepository
    ) {
        this.reviewRepository = reviewRepository;
        this.reportRepository = reportRepository;
        this.bookingRepository = bookingRepository;
        this.profileRepository = profileRepository;
        this.gigRepository = gigRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional
    public TrustDtos.ReviewResponse createOrUpdateReview(UUID bookingId, UserAccount host, TrustDtos.ReviewRequest request) {
        if (host.getRole() != Role.HOST) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only hosts can submit booking reviews.");
        }
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking was not found."));
        if (!booking.getHost().getId().equals(host.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_BOOKING_HOST", "Only the host on this booking can review it.");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "BOOKING_NOT_COMPLETED", "Reviews require a completed booking.");
        }

        BookingReview review = reviewRepository.findByBookingId(bookingId).orElse(null);
        if (review == null) {
            review = new BookingReview(booking, host, request.rating(), normalizeComment(request.comment()));
            return toReviewResponse(reviewRepository.save(review));
        }
        if (review.getCreatedAt().plus(48, ChronoUnit.HOURS).isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "REVIEW_EDIT_EXPIRED", "Review editing is limited to 48 hours.");
        }
        review.update(request.rating(), normalizeComment(request.comment()));
        return toReviewResponse(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public TrustDtos.ReviewSummary publicReviews(UUID artistProfileId) {
        profileRepository.findById(artistProfileId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Artist profile was not found."));
        List<TrustDtos.ReviewResponse> reviews = reviewRepository.findByBookingArtistProfileIdOrderByCreatedAtDesc(artistProfileId)
                .stream().map(TrustService::toReviewResponse).toList();
        double average = reviews.isEmpty() ? 0 : reviews.stream().mapToInt(TrustDtos.ReviewResponse::rating).average().orElse(0);
        return new TrustDtos.ReviewSummary(reviews.size(), average, reviews);
    }

    @Transactional
    public TrustDtos.ReportResponse createReport(UserAccount reporter, TrustDtos.ReportRequest request) {
        validateReportTarget(request.targetType(), request.targetId());
        ContentReport report = new ContentReport(reporter, request.targetType(), request.targetId(), request.reason().trim());
        return toReportResponse(reportRepository.save(report));
    }

    @Transactional(readOnly = true)
    public List<TrustDtos.ReportResponse> reports(UserAccount admin, ReportStatus status) {
        requireAdmin(admin);
        List<ContentReport> reports = status == null
                ? reportRepository.findAllByOrderByCreatedAtDesc()
                : reportRepository.findByStatusOrderByCreatedAtDesc(status);
        return reports.stream().map(TrustService::toReportResponse).toList();
    }

    @Transactional
    public TrustDtos.ReportResponse resolveReport(UUID reportId, UserAccount admin, TrustDtos.ResolveReportRequest request) {
        requireAdmin(admin);
        if (request.status() != ReportStatus.RESOLVED && request.status() != ReportStatus.DISMISSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REPORT_STATUS", "Resolution must be RESOLVED or DISMISSED.");
        }
        ContentReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REPORT_NOT_FOUND", "Report was not found."));
        if (request.hideContent() && request.status() == ReportStatus.RESOLVED) {
            hideTarget(report);
        }
        report.resolve(request.status(), normalizeComment(request.resolutionNote()), admin);
        return toReportResponse(reportRepository.save(report));
    }

    private void validateReportTarget(ReportTargetType type, UUID targetId) {
        boolean exists = switch (type) {
            case ARTIST_PROFILE -> profileRepository.existsById(targetId);
            case GIG -> gigRepository.existsById(targetId);
            case MESSAGE -> messageRepository.existsById(targetId);
        };
        if (!exists) {
            throw new ApiException(HttpStatus.NOT_FOUND, "REPORT_TARGET_NOT_FOUND", "The report target was not found.");
        }
    }

    private void hideTarget(ContentReport report) {
        switch (report.getTargetType()) {
            case ARTIST_PROFILE -> profileRepository.findById(report.getTargetId())
                    .ifPresent(profile -> { profile.setHidden(true); profileRepository.save(profile); });
            case GIG -> gigRepository.findById(report.getTargetId())
                    .ifPresent(gig -> { gig.setHidden(true); gigRepository.save(gig); });
            case MESSAGE -> messageRepository.findById(report.getTargetId())
                    .ifPresent(message -> { message.setHidden(true); messageRepository.save(message); });
        }
    }

    private static void requireAdmin(UserAccount user) {
        if (user.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only admins can manage reports.");
        }
    }

    private static String normalizeComment(String comment) {
        return comment == null || comment.isBlank() ? null : comment.trim();
    }

    private static TrustDtos.ReviewResponse toReviewResponse(BookingReview review) {
        return new TrustDtos.ReviewResponse(
                review.getId(),
                review.getBooking().getId(),
                review.getBooking().getArtistProfile().getId(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }

    private static TrustDtos.ReportResponse toReportResponse(ContentReport report) {
        return new TrustDtos.ReportResponse(
                report.getId(),
                report.getReporter().getId(),
                report.getTargetType(),
                report.getTargetId(),
                report.getReason(),
                report.getStatus(),
                report.getResolutionNote(),
                report.getResolvedBy() == null ? null : report.getResolvedBy().getId(),
                report.getResolvedAt(),
                report.getCreatedAt()
        );
    }
}
