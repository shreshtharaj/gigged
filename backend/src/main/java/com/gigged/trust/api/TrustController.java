package com.gigged.trust.api;

import com.gigged.identity.model.UserAccount;
import com.gigged.trust.model.ReportStatus;
import com.gigged.trust.service.TrustService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class TrustController {
    private final TrustService trustService;

    public TrustController(TrustService trustService) {
        this.trustService = trustService;
    }

    @PutMapping("/host/bookings/{bookingId}/review")
    @PreAuthorize("hasRole('HOST')")
    public TrustDtos.ReviewResponse review(
            @PathVariable UUID bookingId,
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody TrustDtos.ReviewRequest request
    ) {
        return trustService.createOrUpdateReview(bookingId, user, request);
    }

    @GetMapping("/artists/{profileId}/reviews")
    public TrustDtos.ReviewSummary publicReviews(@PathVariable UUID profileId) {
        return trustService.publicReviews(profileId);
    }

    @PostMapping("/reports")
    @PreAuthorize("isAuthenticated()")
    public TrustDtos.ReportResponse report(
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody TrustDtos.ReportRequest request
    ) {
        return trustService.createReport(user, request);
    }

    @GetMapping("/admin/reports")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TrustDtos.ReportResponse> reports(
            @AuthenticationPrincipal UserAccount user,
            @RequestParam(required = false) ReportStatus status
    ) {
        return trustService.reports(user, status);
    }

    @PatchMapping("/admin/reports/{reportId}")
    @PreAuthorize("hasRole('ADMIN')")
    public TrustDtos.ReportResponse resolve(
            @PathVariable UUID reportId,
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody TrustDtos.ResolveReportRequest request
    ) {
        return trustService.resolveReport(reportId, user, request);
    }
}
