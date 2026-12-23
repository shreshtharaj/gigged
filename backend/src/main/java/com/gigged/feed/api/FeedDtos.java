package com.gigged.feed.api;

import com.gigged.feed.model.FeedPostType;
import com.gigged.identity.model.Role;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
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
            long likeCount,
            long commentCount,
            long shareCount,
            boolean likedByMe,
            Instant createdAt
    ) {
    }

    public record AddCommentRequest(
            @NotNull @Size(min = 1, max = 500) String content
    ) {
    }

    public record CommentResponse(
            UUID id,
            UUID authorId,
            String authorName,
            String content,
            Instant createdAt
    ) {
    }

    public record LikeResponse(boolean liked, long likeCount) {
    }

    public record ShareResponse(long shareCount) {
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

    public record StoryGroupResponse(
            UUID authorId,
            String authorName,
            Role authorRole,
            String authorProfileImageUrl,
            boolean mine,
            List<StoryResponse> stories
    ) {
    }

    public record StoryResponse(
            UUID id,
            String mediaUrl,
            String mediaType,
            Instant createdAt,
            Instant expiresAt
    ) {
    }

    public enum FollowListType {
        FOLLOWERS,
        FOLLOWING
    }
}
