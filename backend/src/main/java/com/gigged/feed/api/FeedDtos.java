package com.gigged.feed.api;

import com.gigged.feed.model.FeedPostType;
import com.gigged.identity.model.Role;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class FeedDtos {
    private FeedDtos() {
    }

    public record CreatePostRequest(
            @Size(max = 2000) String content,
            @NotNull FeedPostType type,
            LocalDate eventDate
    ) {
    }

    public record PostResponse(
            UUID id,
            UUID authorId,
            String authorName,
            Role authorRole,
            String authorProfileImageUrl,
            String content,
            FeedPostType type,
            LocalDate eventDate,
            String mediaUrl,
            String mediaType,
            boolean following,
            Instant createdAt
    ) {
    }

    public record FollowResponse(UUID userId, boolean following) {
    }

    public record FollowSummaryResponse(long followers, long following) {
    }

    public record FollowedMemberResponse(
            UUID userId,
            String name,
            Role role,
            String profileImageUrl,
            boolean following
    ) {
    }

    public enum FollowListType {
        FOLLOWERS,
        FOLLOWING
    }
}
