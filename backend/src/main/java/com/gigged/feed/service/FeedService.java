package com.gigged.feed.service;

import com.gigged.artist.model.ArtistProfile;
import com.gigged.artist.repository.ArtistProfileRepository;
import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.feed.api.FeedDtos;
import com.gigged.feed.model.FeedPost;
import com.gigged.feed.model.FeedPostType;
import com.gigged.feed.repository.FeedPostRepository;
import com.gigged.feed.repository.UserFollowRepository;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class FeedService {
    private final FeedPostRepository postRepository;
    private final UserFollowRepository followRepository;
    private final ArtistProfileRepository profileRepository;
    private final FeedMediaStorageService mediaStorageService;

    public FeedService(
            FeedPostRepository postRepository,
            UserFollowRepository followRepository,
            ArtistProfileRepository profileRepository,
            FeedMediaStorageService mediaStorageService
    ) {
        this.postRepository = postRepository;
        this.followRepository = followRepository;
        this.profileRepository = profileRepository;
        this.mediaStorageService = mediaStorageService;
    }

    @Transactional(readOnly = true)
    public PageResponse<FeedDtos.PostResponse> feed(UserAccount user, boolean followingOnly, int page, int size) {
        requireMember(user);
        if (page < 0 || size < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Page must be zero or greater and size must be positive.");
        }
        Pageable pageable = PageRequest.of(page, Math.min(size, 50), Sort.by(Sort.Direction.DESC, "createdAt"));
        List<UUID> followedIds = followRepository.findFollowedIds(user.getId());
        Page<FeedPost> posts;
        if (followingOnly) {
            if (followedIds.isEmpty()) {
                return PageResponse.from(Page.<FeedPost>empty(pageable), post -> toResponse(post, false, null));
            }
            posts = postRepository.findByAuthorIdInOrderByCreatedAtDesc(followedIds, pageable);
        } else {
            posts = postRepository.findAllByOrderByCreatedAtDesc(pageable);
        }

        Set<UUID> authorIds = posts.getContent().stream()
                .map(post -> post.getAuthor().getId())
                .collect(Collectors.toSet());
        Set<UUID> authorsFollowed = authorIds.isEmpty()
                ? Set.of()
                : Set.copyOf(followRepository.findFollowedIds(user.getId(), authorIds));
        Map<UUID, ArtistProfile> profiles = profilesByOwnerId(authorIds);
        return PageResponse.from(posts, post -> toResponse(
                post,
                authorsFollowed.contains(post.getAuthor().getId()),
                profiles.get(post.getAuthor().getId())
        ));
    }

    @Transactional
    public FeedDtos.PostResponse create(UserAccount author, FeedDtos.CreatePostRequest request, MultipartFile media) {
        requireMember(author);
        String content = request.content() == null ? "" : request.content().trim();
        if (content.isEmpty() && (media == null || media.isEmpty())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "POST_CONTENT_REQUIRED", "Add a caption or photo/video before sharing.");
        }
        if (request.type() == FeedPostType.EVENT) {
            if (author.getRole() != Role.HOST) {
                throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only hosts can publish event announcements.");
            }
            if (content.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "POST_CONTENT_REQUIRED", "Add event details before sharing an event announcement.");
            }
            if (request.eventDate() == null || request.eventDate().isBefore(LocalDate.now())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_EVENT_DATE", "Event announcements need an event date that is today or later.");
            }
        } else if (request.eventDate() != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_EVENT_DATE", "Only event announcements can include an event date.");
        }

        FeedPost post = postRepository.save(new FeedPost(
                author,
                content,
                request.type(),
                request.eventDate()
        ));
        if (media != null) {
            FeedMediaStorageService.StoredMedia storedMedia = mediaStorageService.store(media);
            post.attachMedia(storedMedia.url(), storedMedia.contentType());
            post = postRepository.save(post);
        }
        ArtistProfile profile = profileRepository.findByOwnerId(author.getId()).orElse(null);
        return toResponse(post, false, profile);
    }

    @Transactional
    public void delete(UUID postId, UserAccount user) {
        FeedPost post = postRepository.findById(postId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POST_NOT_FOUND", "Feed post was not found."));
        if (!post.getAuthor().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_POST_AUTHOR", "Only the author can delete this feed post.");
        }
        if (post.getMediaUrl() != null) {
            mediaStorageService.delete(post.getMediaUrl());
        }
        postRepository.delete(post);
    }

    private Map<UUID, ArtistProfile> profilesByOwnerId(Collection<UUID> ownerIds) {
        if (ownerIds.isEmpty()) {
            return Map.of();
        }
        return profileRepository.findByOwnerIdIn(ownerIds).stream()
                .collect(Collectors.toMap(profile -> profile.getOwner().getId(), Function.identity()));
    }

    private static FeedDtos.PostResponse toResponse(FeedPost post, boolean following, ArtistProfile profile) {
        return new FeedDtos.PostResponse(
                post.getId(),
                post.getAuthor().getId(),
                profile == null ? post.getAuthor().getName() : profile.getDisplayName(),
                post.getAuthor().getRole(),
                post.getAuthor().getProfileImageUrl(),
                post.getContent(),
                post.getType(),
                post.getEventDate(),
                post.getMediaUrl(),
                post.getMediaType(),
                following,
                post.getCreatedAt()
        );
    }

    private static void requireMember(UserAccount user) {
        if (user.getRole() != Role.HOST && user.getRole() != Role.ARTIST) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only hosts and artists can use the feed.");
        }
    }
}
