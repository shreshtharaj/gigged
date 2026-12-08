package com.gigged.identity.profile;

import com.gigged.common.error.ApiException;
import com.gigged.identity.model.UserAccount;
import com.gigged.identity.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UserProfileService {
    private final UserRepository userRepository;
    private final ProfileImageStorageService imageStorage;

    public UserProfileService(UserRepository userRepository, ProfileImageStorageService imageStorage) {
        this.userRepository = userRepository;
        this.imageStorage = imageStorage;
    }

    @Transactional(readOnly = true)
    public UserProfileDtos.ProfileResponse getProfile(UserAccount authenticatedUser) {
        return toResponse(authenticatedUser);
    }

    @Transactional
    public UserProfileDtos.ProfileResponse updateProfile(
            UserAccount authenticatedUser,
            UserProfileDtos.UpdateProfileRequest request
    ) {
        UserAccount user = userRepository.findById(authenticatedUser.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found."));
        user.setName(request.name().trim());
        return toResponse(user);
    }

    @Transactional
    public UserProfileDtos.ProfileResponse updateProfileImage(UserAccount authenticatedUser, MultipartFile image) {
        UserAccount user = userRepository.findById(authenticatedUser.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account was not found."));
        user.setProfileImageUrl(imageStorage.store(user.getId(), image));
        return toResponse(user);
    }

    private UserProfileDtos.ProfileResponse toResponse(UserAccount user) {
        return new UserProfileDtos.ProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getProfileImageUrl()
        );
    }
}
