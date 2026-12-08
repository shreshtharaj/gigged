package com.gigged.messaging.api;

import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.identity.model.UserAccount;
import com.gigged.messaging.service.ArtistConversationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/artist-collaborations")
@PreAuthorize("hasRole('ARTIST')")
public class ArtistConversationController {
    private final ArtistConversationService conversationService;

    public ArtistConversationController(ArtistConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping
    public CollaborationDtos.ConversationResponse startConversation(
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody CollaborationDtos.StartConversationRequest request
    ) {
        return conversationService.startConversation(user, request);
    }

    @GetMapping
    public PageResponse<CollaborationDtos.ConversationResponse> listConversations(
            @AuthenticationPrincipal UserAccount user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        validatePage(page, size);
        return conversationService.listConversations(user, page, size);
    }

    @GetMapping("/{conversationId}/messages")
    public PageResponse<CollaborationDtos.MessageResponse> messages(
            @AuthenticationPrincipal UserAccount user,
            @PathVariable UUID conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        validatePage(page, size);
        return conversationService.messages(conversationId, user, page, size, false);
    }

    @PostMapping("/{conversationId}/messages")
    public CollaborationDtos.MessageResponse sendMessage(
            @AuthenticationPrincipal UserAccount user,
            @PathVariable UUID conversationId,
            @Valid @RequestBody CollaborationDtos.MessageRequest request
    ) {
        return conversationService.sendMessage(conversationId, user, request);
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "Page must be zero or greater and page size must be between 1 and 100.");
        }
    }
}