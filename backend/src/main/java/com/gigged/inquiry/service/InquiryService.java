package com.gigged.inquiry.service;

import com.gigged.artist.model.ArtistProfile;
import com.gigged.artist.repository.ArtistProfileRepository;
import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.gig.model.Gig;
import com.gigged.gig.model.GigApplication;
import com.gigged.gig.repository.GigRepository;
import com.gigged.gig.repository.GigApplicationRepository;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import com.gigged.inquiry.api.InquiryDtos;
import com.gigged.inquiry.model.InquiryConversation;
import com.gigged.inquiry.model.InquiryMessage;
import com.gigged.inquiry.repository.InquiryConversationRepository;
import com.gigged.inquiry.repository.InquiryMessageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class InquiryService {
    private final InquiryConversationRepository conversationRepository;
    private final InquiryMessageRepository messageRepository;
    private final ArtistProfileRepository profileRepository;
    private final GigRepository gigRepository;
    private final GigApplicationRepository applicationRepository;

    public InquiryService(
            InquiryConversationRepository conversationRepository,
            InquiryMessageRepository messageRepository,
            ArtistProfileRepository profileRepository,
            GigRepository gigRepository,
            GigApplicationRepository applicationRepository
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.profileRepository = profileRepository;
        this.gigRepository = gigRepository;
        this.applicationRepository = applicationRepository;
    }

    @Transactional
    public InquiryDtos.ConversationResponse start(UserAccount host, InquiryDtos.StartRequest request) {
        requireRole(host, Role.HOST);
        ArtistProfile profile = profileRepository.findById(request.artistProfileId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Artist profile was not found."));
        if (profile.isHidden()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Artist profile was not found.");
        }

        final Gig gig;
        if (request.gigId() == null) {
            gig = null;
        } else {
            Gig requestedGig = gigRepository.findById(request.gigId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GIG_NOT_FOUND", "Gig was not found."));
            if (!requestedGig.getHost().getId().equals(host.getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "NOT_GIG_OWNER", "Only the gig host can start this inquiry.");
            }
            if (requestedGig.isHidden()) {
                throw new ApiException(HttpStatus.NOT_FOUND, "GIG_NOT_FOUND", "Gig was not found.");
            }
            gig = requestedGig;
        }

        InquiryConversation conversation = conversationRepository
                .findByHostIdAndArtistProfileId(host.getId(), profile.getId())
                .stream()
                .filter(existing -> sameGig(existing.getGig(), gig))
                .findFirst()
                .orElseGet(() -> conversationRepository.save(new InquiryConversation(host, profile, gig)));

        saveMessage(conversation, host, request.firstMessage());
        return toConversationResponse(conversation, host.getId());
    }

    @Transactional
    public InquiryDtos.ConversationResponse startForApplication(UserAccount user, UUID applicationId) {
        if (user.getRole() != Role.HOST && user.getRole() != Role.ARTIST) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only hosts and artists can use messaging.");
        }
        GigApplication application = applicationRepository.findWithLockById(applicationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found."));
        UserAccount host = application.getGig().getHost();
        UserAccount artist = application.getArtistProfile().getOwner();
        if (!host.getId().equals(user.getId()) && !artist.getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "APPLICATION_NOT_FOUND", "Application was not found.");
        }
        InquiryConversation conversation = conversationRepository.findByApplicationId(applicationId)
                .orElseGet(() -> conversationRepository.save(new InquiryConversation(application)));
        return toConversationResponse(conversation, user.getId());
    }

    @Transactional(readOnly = true)
    public PageResponse<InquiryDtos.ConversationResponse> conversations(UserAccount user, int page, int size) {
        if (user.getRole() != Role.HOST && user.getRole() != Role.ARTIST) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only hosts and artists can use inquiry messaging.");
        }
        Page<InquiryConversation> conversations = conversationRepository.findByHostIdOrArtistProfileOwnerId(
                user.getId(),
                user.getId(),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"))
        );
        return PageResponse.from(conversations, conversation -> toConversationResponse(conversation, user.getId()));
    }

    @Transactional(readOnly = true)
    public PageResponse<InquiryDtos.MessageResponse> messages(UUID conversationId, UserAccount user, int page, int size) {
        InquiryConversation conversation = findConversation(conversationId);
        if (!conversation.includes(user.getId())) {
            throw conversationNotFound();
        }
        Page<InquiryMessage> messages = messageRepository.findByConversationIdOrderBySentAtAsc(
                conversationId,
                PageRequest.of(page, size)
        );
        return PageResponse.from(messages, InquiryService::toMessageResponse);
    }

    @Transactional
    public InquiryDtos.MessageResponse sendMessage(UUID conversationId, UserAccount sender, InquiryDtos.MessageRequest request) {
        if (sender.getRole() != Role.HOST && sender.getRole() != Role.ARTIST) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only hosts and artists can send inquiry messages.");
        }
        InquiryConversation conversation = findConversation(conversationId);
        if (!conversation.includes(sender.getId())) {
            throw conversationNotFound();
        }
        return toMessageResponse(saveMessage(conversation, sender, request.body()));
    }

    private InquiryMessage saveMessage(InquiryConversation conversation, UserAccount sender, String body) {
        String normalized = body == null ? "" : body.trim();
        if (normalized.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_MESSAGE", "Message cannot be empty.");
        }
        conversation.touch();
        conversationRepository.save(conversation);
        return messageRepository.save(new InquiryMessage(conversation, sender, normalized));
    }

    private InquiryConversation findConversation(UUID conversationId) {
        return conversationRepository.findById(conversationId).orElseThrow(this::conversationNotFound);
    }

    private ApiException conversationNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "Inquiry conversation was not found.");
    }

    private static void requireRole(UserAccount user, Role role) {
        if (user.getRole() != role) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only hosts can start inquiries.");
        }
    }

    private static boolean sameGig(Gig left, Gig right) {
        if (left == null && right == null) return true;
        if (left == null || right == null) return false;
        return left.getId().equals(right.getId());
    }

    private static InquiryDtos.ConversationResponse toConversationResponse(InquiryConversation conversation, UUID currentUserId) {
        ArtistProfile profile = conversation.getArtistProfile();
        Gig gig = conversation.getGig();
        return new InquiryDtos.ConversationResponse(
                conversation.getId(),
                conversation.getHost().getId(),
                conversation.getHost().getName(),
                conversation.getHost().getProfileImageUrl(),
                profile.getId(),
                profile.getDisplayName(),
                profile.getOwner().getProfileImageUrl(),
                conversation.getApplication() == null ? null : conversation.getApplication().getId(),
                gig == null ? null : gig.getId(),
                gig == null ? null : gig.getTitle(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }

    private static InquiryDtos.MessageResponse toMessageResponse(InquiryMessage message) {
        return new InquiryDtos.MessageResponse(
                message.getId(),
                message.getSender().getId(),
                message.getSender().getName(),
                message.getBody(),
                message.getSentAt()
        );
    }
}
