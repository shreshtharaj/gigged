package com.gigged.inquiry.api;

import com.gigged.common.api.PageResponse;
import com.gigged.identity.model.UserAccount;
import com.gigged.inquiry.service.InquiryService;
import jakarta.validation.Valid;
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
@RequestMapping("/api/inquiries")
public class InquiryController {
    private final InquiryService inquiryService;

    public InquiryController(InquiryService inquiryService) {
        this.inquiryService = inquiryService;
    }

    @PostMapping
    public InquiryDtos.ConversationResponse start(
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody InquiryDtos.StartRequest request
    ) {
        return inquiryService.start(user, request);
    }

    @PostMapping("/applications/{applicationId}")
    public InquiryDtos.ConversationResponse startForApplication(
            @AuthenticationPrincipal UserAccount user,
            @PathVariable UUID applicationId
    ) {
        return inquiryService.startForApplication(user, applicationId);
    }

    @GetMapping
    public PageResponse<InquiryDtos.ConversationResponse> conversations(
            @AuthenticationPrincipal UserAccount user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        return inquiryService.conversations(user, page, size);
    }

    @GetMapping("/{conversationId}/messages")
    public PageResponse<InquiryDtos.MessageResponse> messages(
            @AuthenticationPrincipal UserAccount user,
            @PathVariable UUID conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size
    ) {
        return inquiryService.messages(conversationId, user, page, size);
    }

    @PostMapping("/{conversationId}/messages")
    public InquiryDtos.MessageResponse sendMessage(
            @AuthenticationPrincipal UserAccount user,
            @PathVariable UUID conversationId,
            @Valid @RequestBody InquiryDtos.MessageRequest request
    ) {
        return inquiryService.sendMessage(conversationId, user, request);
    }
}
