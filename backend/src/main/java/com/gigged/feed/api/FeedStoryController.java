package com.gigged.feed.api;

import com.gigged.feed.service.FeedStoryService;
import com.gigged.identity.model.UserAccount;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/feed/stories")
public class FeedStoryController {
    private final FeedStoryService storyService;

    public FeedStoryController(FeedStoryService storyService) {
        this.storyService = storyService;
    }

    @GetMapping
    public List<FeedDtos.StoryGroupResponse> stories(@AuthenticationPrincipal UserAccount user) {
        return storyService.stories(user);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FeedDtos.StoryResponse createStory(
            @AuthenticationPrincipal UserAccount user,
            @RequestPart("media") MultipartFile media
    ) {
        return storyService.create(user, media);
    }

    @GetMapping("/{storyId}/media")
    public ResponseEntity<Resource> media(
            @AuthenticationPrincipal UserAccount user,
            @PathVariable UUID storyId
    ) {
        FeedStoryService.StoryMedia storyMedia = storyService.media(storyId, user);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storyMedia.contentType()))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(new FileSystemResource(storyMedia.path()));
    }

    @DeleteMapping("/{storyId}")
    public void deleteStory(
            @AuthenticationPrincipal UserAccount user,
            @PathVariable UUID storyId
    ) {
        storyService.delete(storyId, user);
    }
}
