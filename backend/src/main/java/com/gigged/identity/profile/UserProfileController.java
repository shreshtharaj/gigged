package com.gigged.identity.profile;

import com.gigged.identity.model.UserAccount;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/me/profile")
public class UserProfileController {
    private final UserProfileService profileService;

    public UserProfileController(UserProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public UserProfileDtos.ProfileResponse getProfile(@AuthenticationPrincipal UserAccount user) {
        return profileService.getProfile(user);
    }

    @PutMapping
    public UserProfileDtos.ProfileResponse updateProfile(
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody UserProfileDtos.UpdateProfileRequest request
    ) {
        return profileService.updateProfile(user, request);
    }

    @PostMapping("/photo")
    public UserProfileDtos.ProfileResponse updatePhoto(
            @AuthenticationPrincipal UserAccount user,
            @RequestParam("file") MultipartFile file
    ) {
        return profileService.updateProfileImage(user, file);
    }
}
