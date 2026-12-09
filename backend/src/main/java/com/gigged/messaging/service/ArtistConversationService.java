package com.gigged.messaging.service;

import com.gigged.artist.model.ArtistProfile;
import com.gigged.artist.repository.ArtistProfileRepository;
import com.gigged.common.api.PageResponse;
import com.gigged.common.error.ApiException;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import com.gigged.messaging.api.CollaborationDtos;
import com.gigged.messaging.model.ArtistConversation;
import com.gigged.messaging.model.ArtistMessage;
import com.gigged.messaging.repository.ArtistConversationRepository;
import com.gigged.messaging.repository.ArtistMessageRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ArtistConversationService {
    private final ArtistConversationRepository conversationRepository;
    private final ArtistMessageRepository messageRepository;
    private final ArtistProfileRepository profileRepository;

    public ArtistConversationService(
            ArtistConversationRepository conversationRepository,
            ArtistMessageRepository messageRepository,
            ArtistProfileRepository profileRepository
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public CollaborationDtos.ConversationResponse startConversation(
            UserAccount sender,
            CollaborationDtos.StartConversationRequest request
    ) {
        requireArtist(sender);
        ArtistProfile recipientProfile = profileRepository.findById(request.recipientProfileId())
                .filter(ArtistProfile::isOpenToCollaboration)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "COLLABORATOR_NOT_FOUND",
                        "This artist is not available for collaboration."
                ));

        UserAccount recipient = recipientProfile.getOwner();
        if (recipient.getId().equals(sender.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SELF_MESSAGE", "You cannot start a conversation with yourself.");
        }

        UserAccount artistOne = sender.getId().compareTo(recipient.getId()) < 0 ? sender : recipient;
        UserAccount artistTwo = artistOne.getId().equals(sender.getId()) ? recipient : sender;
        ArtistConversation conversation = conversationRepository
                .findByArtistOneIdAndArtistTwoId(artistOne.getId(), artistTwo.getId())
                .orElseGet(() -> conversationRepository.save(new ArtistConversation(
                        artistOne,
                        artistTwo,
                        request.purpose(),
                        normalizeOptional(request.roleSought()),
                        normalizeOptional(request.preferredStyle()),
                        request.proposedDate(),
                        normalizeOptional(request.city())
                )));

        saveMessage(conversation, sender, request.firstMessage());
        return toResponse(conversation, sender.getId());
    }

    @Transactional(readOnly = true)
    public PageResponse<CollaborationDtos.ConversationResponse> listConversations(UserAccount currentUser, int page, int size) {
        requireArtist(currentUser);
        Page<ArtistConversation> conversations = conversationRepository.findByArtistOneIdOrArtistTwoId(
                currentUser.getId(),
                currentUser.getId(),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"))
        );
        return PageResponse.from(conversations, conversation -> toResponse(conversation, currentUser.getId()));
    }

    @Transactional(readOnly = true)
    public PageResponse<CollaborationDtos.MessageResponse> messages(
            UUID conversationId,
            UserAccount currentUser,
            int page,
            int size,
            boolean moderator
    ) {
        ArtistConversation conversation = findConversation(conversationId);
        if (!moderator && !conversation.includes(currentUser.getId())) {
            throw conversationNotFound();
        }
        Page<ArtistMessage> messages = messageRepository.findByConversationIdOrderBySentAtAsc(
                conversationId,
                PageRequest.of(page, size, Sort.unsorted())
        );
        return PageResponse.from(messages, ArtistConversationService::toMessageResponse);
    }

    @Transactional
    public CollaborationDtos.MessageResponse sendMessage(
            UUID conversationId,
            UserAccount sender,
            CollaborationDtos.MessageRequest request
    ) {
        requireArtist(sender);
        ArtistConversation conversation = findConversation(conversationId);
        if (!conversation.includes(sender.getId())) {
            throw conversationNotFound();
        }
        return toMessageResponse(saveMessage(conversation, sender, request.body()));
    }

    private ArtistMessage saveMessage(ArtistConversation conversation, UserAccount sender, String body) {
        String normalized = body.trim();
        if (normalized.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_MESSAGE", "Message cannot be empty.");
        }
        conversation.touch();
        conversationRepository.save(conversation);
        return messageRepository.save(new ArtistMessage(conversation, sender, normalized));
    }

    private ArtistConversation findConversation(UUID conversationId) {
        return conversationRepository.findById(conversationId).orElseThrow(this::conversationNotFound);
    }

    private ApiException conversationNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "Conversation was not found.");
    }

    private void requireArtist(UserAccount user) {
        if (user.getRole() != Role.ARTIST) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only artist accounts can use collaboration messaging.");
        }
    }

    private CollaborationDtos.ConversationResponse toResponse(ArtistConversation conversation, UUID currentUserId) {
        UserAccount partner = conversation.otherArtist(currentUserId);
        ArtistProfile partnerProfile = profileRepository.findByOwnerId(partner.getId()).orElse(null);
        return new CollaborationDtos.ConversationResponse(
                conversation.getId(),
                partnerProfile == null ? null : partnerProfile.getId(),
                partnerProfile == null ? partner.getName() : partnerProfile.getDisplayName(),
                partnerProfile == null ? null : partnerProfile.getCity(),
                partner.getProfileImageUrl(),
                conversation.getPurpose(),
                conversation.getRoleSought(),
                conversation.getPreferredStyle(),
                conversation.getProposedDate(),
                conversation.getCity(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }

    private static CollaborationDtos.MessageResponse toMessageResponse(ArtistMessage message) {
        return new CollaborationDtos.MessageResponse(
                message.getId(),
                message.getSender().getId(),
                message.getSender().getName(),
                message.isHidden() ? "[Message hidden by moderation]" : message.getBody(),
                message.getSentAt()
        );
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}