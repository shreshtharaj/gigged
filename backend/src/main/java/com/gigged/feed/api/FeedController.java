package com.gigged.feed.api;

import com.gigged.common.api.PageResponse;
import com.gigged.feed.service.FeedService;
import com.gigged.feed.service.FollowService;
import com.gigged.identity.model.UserAccount;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class FeedController {
    private final FeedService feedService;
    private final FollowService followService;

    public FeedController(FeedService feedService, FollowService followService) {
        this.feedService = feedService;
        this.followService = followService;
    }

    @GetMapping("/feed/posts")
    public PageResponse<FeedDtos.PostResponse> feed(
            @AuthenticationPrincipal UserAccount user,
            @RequestParam(defaultValue = "false") boolean followingOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return feedService.feed(user, followingOnly, page, size);
    }

    @PostMapping(value = "/feed/posts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FeedDtos.PostResponse createPost(
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestPart("post") FeedDtos.CreatePostRequest request,
            @RequestPart(value = "media", required = false) MultipartFile media
    ) {
        return feedService.create(user, request, media);
    }

    @DeleteMapping("/feed/posts/{postId}")
    public void deletePost(@AuthenticationPrincipal UserAccount user, @PathVariable UUID postId) {
        feedService.delete(postId, user);
    }

    @PostMapping("/feed/posts/{postId}/like")
    public FeedDtos.LikeResponse toggleLike(@AuthenticationPrincipal UserAccount user, @PathVariable UUID postId) {
        return feedService.toggleLike(postId, user);
    }

    @DeleteMapping("/feed/posts/{postId}/like")
    public FeedDtos.LikeResponse unlike(@AuthenticationPrincipal UserAccount user, @PathVariable UUID postId) {
        return feedService.toggleLike(postId, user);
    }

    @GetMapping("/feed/posts/{postId}/comments")
    public PageResponse<FeedDtos.CommentResponse> comments(
            @PathVariable UUID postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return feedService.comments(postId, page, size);
    }

    @PostMapping("/feed/posts/{postId}/comments")
    public FeedDtos.CommentResponse addComment(
            @AuthenticationPrincipal UserAccount user,
            @PathVariable UUID postId,
            @Valid @RequestBody FeedDtos.AddCommentRequest request
    ) {
        return feedService.addComment(postId, user, request);
    }

    @PostMapping("/feed/posts/{postId}/share")
    public FeedDtos.ShareResponse share(@AuthenticationPrincipal UserAccount user, @PathVariable UUID postId) {
        return feedService.recordShare(postId, user);
    }

    @PostMapping("/follows/{userId}")
    public FeedDtos.FollowResponse follow(@AuthenticationPrincipal UserAccount user, @PathVariable UUID userId) {
        return followService.follow(user, userId);
    }

    @DeleteMapping("/follows/{userId}")
    public FeedDtos.FollowResponse unfollow(@AuthenticationPrincipal UserAccount user, @PathVariable UUID userId) {
        return followService.unfollow(user, userId);
    }

    @GetMapping("/follows/summary")
    public FeedDtos.FollowSummaryResponse followSummary(@AuthenticationPrincipal UserAccount user) {
        return followService.summary(user);
    }

    @GetMapping("/follows")
    public PageResponse<FeedDtos.FollowedMemberResponse> followList(
            @AuthenticationPrincipal UserAccount user,
            @RequestParam(defaultValue = "FOLLOWING") FeedDtos.FollowListType direction,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        return followService.list(user, direction, page, size);
    }
}
