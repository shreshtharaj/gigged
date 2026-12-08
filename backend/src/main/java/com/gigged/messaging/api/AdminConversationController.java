package com.gigged.messaging.api;

import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.messaging.service.ArtistConversationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/admin/artist-collaborations")
@PreAuthorize("hasRole('ADMIN')")
public class AdminConversationController {
    private final ArtistConversationService conversationService;

    public AdminConversationController(ArtistConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping("/{conversationId}/messages")
    public PageResponse<CollaborationDtos.MessageResponse> moderationMessages(
            @PathVariable UUID conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "Page must be zero or greater and page size must be between 1 and 100.");
        }
        return conversationService.messages(conversationId, null, page, size, true);
    }
}