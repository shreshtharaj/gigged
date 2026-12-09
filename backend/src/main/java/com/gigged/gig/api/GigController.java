package com.gigged.gig.api;

import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.gig.model.GigApplicationStatus;
import com.gigged.gig.service.GigService;
import com.gigged.identity.model.UserAccount;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class GigController {
    private final GigService gigService;

    public GigController(GigService gigService) {
        this.gigService = gigService;
    }

    @GetMapping("/gigs")
    public PageResponse<GigDtos.GigResponse> search(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) LocalDate eventDate,
            @RequestParam(required = false) LocalDate eventDateFrom,
            @RequestParam(required = false) LocalDate eventDateTo,
            @RequestParam(required = false) Long budgetMinPaise,
            @RequestParam(required = false) Long budgetMaxPaise,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        validatePage(page, size);
        return gigService.search(new GigDtos.SearchFilters(
                category,
                city,
                eventDate,
                eventDateFrom,
                eventDateTo,
                budgetMinPaise,
                budgetMaxPaise
        ), page, size);
    }

    @GetMapping("/gigs/{gigId}")
    public GigDtos.GigResponse getGig(@PathVariable UUID gigId) {
        return gigService.getPublicGig(gigId);
    }

    @GetMapping("/host/gigs")
    @PreAuthorize("hasRole('HOST')")
    public List<GigDtos.GigResponse> myGigs(@AuthenticationPrincipal UserAccount user) {
        return gigService.myGigs(user);
    }

    @PostMapping("/host/gigs")
    @PreAuthorize("hasRole('HOST')")
    public GigDtos.GigResponse createGig(
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody GigDtos.GigRequest request
    ) {
        return gigService.create(user, request);
    }

    @PutMapping("/host/gigs/{gigId}")
    @PreAuthorize("hasRole('HOST')")
    public GigDtos.GigResponse updateGig(
            @PathVariable UUID gigId,
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody GigDtos.GigRequest request
    ) {
        return gigService.update(gigId, user, request);
    }

    @PostMapping("/host/gigs/{gigId}/close")
    @PreAuthorize("hasRole('HOST')")
    public GigDtos.GigResponse closeGig(
            @PathVariable UUID gigId,
            @AuthenticationPrincipal UserAccount user
    ) {
        return gigService.close(gigId, user);
    }

    @PostMapping("/gigs/{gigId}/applications")
    @PreAuthorize("hasRole('ARTIST')")
    public GigDtos.GigApplicationResponse apply(
            @PathVariable UUID gigId,
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody(required = false) GigDtos.GigApplicationRequest request
    ) {
        GigDtos.GigApplicationRequest applicationRequest = request == null
                ? new GigDtos.GigApplicationRequest(null, null)
                : request;
        return gigService.apply(gigId, user, applicationRequest);
    }

    @DeleteMapping("/gigs/{gigId}/applications/{applicationId}")
    @PreAuthorize("hasRole('ARTIST')")
    public void withdraw(
            @PathVariable UUID gigId,
            @PathVariable UUID applicationId,
            @AuthenticationPrincipal UserAccount user
    ) {
        gigService.withdraw(gigId, applicationId, user);
    }

    @GetMapping("/artist/applications")
    @PreAuthorize("hasRole('ARTIST')")
    public List<GigDtos.GigApplicationResponse> myApplications(
            @AuthenticationPrincipal UserAccount user
    ) {
        return gigService.myApplications(user);
    }

    @GetMapping("/host/gigs/{gigId}/applications")
    @PreAuthorize("hasRole('HOST')")
    public List<GigDtos.GigApplicationResponse> applicants(
            @PathVariable UUID gigId,
            @AuthenticationPrincipal UserAccount user
    ) {
        return gigService.applicants(gigId, user);
    }

    @PatchMapping("/host/gigs/{gigId}/applications/{applicationId}")
    @PreAuthorize("hasRole('HOST')")
    public GigDtos.GigApplicationResponse decideApplication(
            @PathVariable UUID gigId,
            @PathVariable UUID applicationId,
            @AuthenticationPrincipal UserAccount user,
            @RequestParam GigApplicationStatus decision
    ) {
        return gigService.decideApplication(gigId, applicationId, user, decision);
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 50) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_PAGE",
                    "Page must be zero or greater and page size must be between 1 and 50."
            );
        }
    }
}
