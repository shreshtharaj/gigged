package com.gigged.feed.service;

import com.gigged.common.error.ApiException;
import com.gigged.feed.api.FeedDtos;
import com.gigged.feed.model.FeedStory;
import com.gigged.feed.repository.FeedStoryRepository;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class FeedStoryService {
    private final FeedStoryRepository storyRepository;
    private final FeedMediaStorageService mediaStorageService;

    public FeedStoryService(
            FeedStoryRepository storyRepository,
            FeedMediaStorageService mediaStorageService
    ) {
        this.storyRepository = storyRepository;
        this.mediaStorageService = mediaStorageService;
    }

    @Transactional(readOnly = true)
    public List<FeedDtos.StoryGroupResponse> stories(UserAccount viewer) {
        requireMember(viewer);
        List<FeedStory> activeStories = storyRepository.findActiveForUserAndFollowing(viewer.getId(), Instant.now());
        Map<UUID, List<FeedStory>> groupedStories = new LinkedHashMap<>();
        for (FeedStory story : activeStories) {
            groupedStories.computeIfAbsent(story.getAuthor().getId(), ignored -> new ArrayList<>()).add(story);
        }

        List<FeedDtos.StoryGroupResponse> groups = groupedStories.values().stream()
                .map(authorStories -> toGroup(authorStories, viewer.getId()))
                .sorted(Comparator
                        .comparing(FeedDtos.StoryGroupResponse::mine).reversed()
                        .thenComparing(group -> group.stories().get(group.stories().size() - 1).createdAt(),
                                Comparator.reverseOrder()))
                .toList();
        return groups;
    }

    @Transactional
    public FeedDtos.StoryResponse create(UserAccount author, MultipartFile media) {
        requireMember(author);
        FeedMediaStorageService.StoredStoryMedia storedMedia = mediaStorageService.storeStory(media);
        try {
            FeedStory story = storyRepository.save(new FeedStory(author, storedMedia.key(), storedMedia.contentType()));
            return toResponse(story);
        } catch (RuntimeException exception) {
            try {
                mediaStorageService.deleteStoryMedia(storedMedia.key());
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    @Transactional
    public void delete(UUID storyId, UserAccount user) {
        requireMember(user);
        FeedStory story = storyRepository.findById(storyId)
                .orElseThrow(() -> storyNotFound());
        if (!story.getAuthor().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_STORY_AUTHOR", "Only the author can delete this story.");
        }
        mediaStorageService.deleteStoryMedia(story.getMediaKey());
        storyRepository.delete(story);
    }

    @Transactional(readOnly = true)
    public StoryMedia media(UUID storyId, UserAccount viewer) {
        requireMember(viewer);
        FeedStory story = storyRepository.findById(storyId)
                .filter(activeStory -> activeStory.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> storyNotFound());
        return new StoryMedia(mediaStorageService.getStoryMediaPath(story.getMediaKey()), story.getMediaType());
    }

    @Scheduled(fixedDelay = 900_000)
    @Transactional
    public void removeExpiredStories() {
        List<FeedStory> expiredStories = storyRepository.findAllByExpiresAtLessThanEqual(Instant.now());
        for (FeedStory story : expiredStories) {
            mediaStorageService.deleteStoryMedia(story.getMediaKey());
        }
        storyRepository.deleteAll(expiredStories);
    }

    private FeedDtos.StoryGroupResponse toGroup(List<FeedStory> stories, UUID viewerId) {
        UserAccount author = stories.get(0).getAuthor();
        return new FeedDtos.StoryGroupResponse(
                author.getId(),
                author.getName(),
                author.getRole(),
                author.getProfileImageUrl(),
                author.getId().equals(viewerId),
                stories.stream().map(this::toResponse).toList()
        );
    }

    private FeedDtos.StoryResponse toResponse(FeedStory story) {
        return new FeedDtos.StoryResponse(
                story.getId(),
                "/api/feed/stories/" + story.getId() + "/media",
                story.getMediaType(),
                story.getCreatedAt(),
                story.getExpiresAt()
        );
    }

    private static ApiException storyNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "STORY_NOT_FOUND", "This story is no longer available.");
    }

    private static void requireMember(UserAccount user) {
        if (user.getRole() != Role.HOST && user.getRole() != Role.ARTIST) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only hosts and artists can use stories.");
        }
    }

    public record StoryMedia(Path path, String contentType) {
    }
}
