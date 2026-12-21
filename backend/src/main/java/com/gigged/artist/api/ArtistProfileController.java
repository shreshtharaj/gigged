package com.gigged.artist.api;

import com.gigged.artist.service.ArtistProfileService;
import com.gigged.artist.service.GeminiBioService;
import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.identity.model.UserAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Validated
public class ArtistProfileController {
    private final ArtistProfileService profileService;
    private final GeminiBioService bioService;

    public ArtistProfileController(ArtistProfileService profileService, GeminiBioService bioService) {
        this.profileService = profileService;
        this.bioService = bioService;
    }

    @GetMapping("/artists")
    public PageResponse<ArtistDtos.ProfileResponse> search(
            @RequestParam(required = false) @Size(max = 30) String username,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String instrument,
            @RequestParam(required = false) String style,
            @RequestParam(required = false) String roleSeeking,
            @RequestParam(required = false) Long minPricePaise,
            @RequestParam(required = false) Long maxPricePaise,
            @RequestParam(required = false) LocalDate availableDate,
            @RequestParam(defaultValue = "false") boolean collaboratorsOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        validatePage(page, size);
        ArtistDtos.SearchFilters filters = new ArtistDtos.SearchFilters(
                collaboratorsOnly,
                username,
                category,
                city,
                genre,
                instrument,
                style,
                roleSeeking,
                minPricePaise,
                maxPricePaise,
                availableDate
        );
        return profileService.search(filters, page, size);
    }

    @GetMapping("/artists/{profileId}")
    public ArtistDtos.ProfileResponse publicProfile(@PathVariable UUID profileId) {
        return profileService.getPublicProfile(profileId);
    }

    @GetMapping("/artists/me/profile")
    @PreAuthorize("hasRole('ARTIST')")
    public ArtistDtos.ProfileResponse myProfile(@AuthenticationPrincipal UserAccount user) {
        return profileService.getMyProfile(user);
    }

    @PutMapping("/artists/me/profile")
    @PreAuthorize("hasRole('ARTIST')")
    public ArtistDtos.ProfileResponse saveMyProfile(
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody ArtistDtos.ProfileRequest request
    ) {
        return profileService.saveMyProfile(user, request);
    }

    @org.springframework.web.bind.annotation.PostMapping("/artists/me/profile/bio-draft")
    @PreAuthorize("hasRole('ARTIST')")
    public ArtistDtos.BioGenerationResponse generateBio(
            @Valid @RequestBody ArtistDtos.BioGenerationRequest request
    ) {
        return bioService.generateBio(request);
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