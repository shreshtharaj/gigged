package com.gigged.feed.service;

import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.feed.api.FeedDtos;
import com.gigged.feed.repository.UserFollowRepository;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import com.gigged.identity.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class FollowService {
    private final UserFollowRepository followRepository;
    private final UserRepository userRepository;

    public FollowService(UserFollowRepository followRepository, UserRepository userRepository) {
        this.followRepository = followRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public FeedDtos.FollowResponse follow(UserAccount follower, UUID followedId) {
        requireMember(follower);
        if (follower.getId().equals(followedId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CANNOT_FOLLOW_SELF", "You cannot follow your own account.");
        }
        UserAccount followed = userRepository.findById(followedId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User was not found."));
        if (followed.getRole() != Role.HOST && followed.getRole() != Role.ARTIST) {
            throw new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User was not found.");
        }
        followRepository.insertIfAbsent(UUID.randomUUID(), follower.getId(), followedId);
        return new FeedDtos.FollowResponse(followedId, true);
    }

    @Transactional
    public FeedDtos.FollowResponse unfollow(UserAccount follower, UUID followedId) {
        requireMember(follower);
        followRepository.deleteByFollowerIdAndFollowedId(follower.getId(), followedId);
        return new FeedDtos.FollowResponse(followedId, false);
    }

    @Transactional(readOnly = true)
    public FeedDtos.FollowSummaryResponse summary(UserAccount user) {
        requireMember(user);
        return new FeedDtos.FollowSummaryResponse(
                followRepository.countFollowers(user.getId()),
                followRepository.countFollowing(user.getId())
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<FeedDtos.FollowedMemberResponse> list(
            UserAccount user,
            FeedDtos.FollowListType direction,
            int page,
            int size
    ) {
        requireMember(user);
        if (page < 0 || size < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Page must be zero or greater and size must be positive.");
        }

        Page<UserAccount> accounts = direction == FeedDtos.FollowListType.FOLLOWERS
                ? followRepository.findFollowers(user.getId(), PageRequest.of(page, Math.min(size, 50)))
                : followRepository.findFollowing(user.getId(), PageRequest.of(page, Math.min(size, 50)));
        List<UUID> accountIds = accounts.getContent().stream().map(UserAccount::getId).toList();
        Set<UUID> followedIds = direction == FeedDtos.FollowListType.FOLLOWING
                ? Set.copyOf(accountIds)
                : accountIds.isEmpty()
                        ? Set.of()
                        : Set.copyOf(followRepository.findFollowedIds(user.getId(), accountIds));

        return PageResponse.from(accounts, account -> new FeedDtos.FollowedMemberResponse(
                account.getId(),
                account.getName(),
                account.getRole(),
                account.getProfileImageUrl(),
                followedIds.contains(account.getId())
        ));
    }

    private static void requireMember(UserAccount user) {
        if (user.getRole() != Role.HOST && user.getRole() != Role.ARTIST) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only hosts and artists can follow accounts.");
        }
    }
}
