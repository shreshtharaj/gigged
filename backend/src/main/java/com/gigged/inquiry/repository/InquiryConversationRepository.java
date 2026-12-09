package com.gigged.inquiry.repository;

import com.gigged.inquiry.model.InquiryConversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InquiryConversationRepository extends JpaRepository<InquiryConversation, UUID> {
    Page<InquiryConversation> findByHostIdOrArtistProfileOwnerId(UUID hostId, UUID artistOwnerId, Pageable pageable);
    List<InquiryConversation> findByHostIdAndArtistProfileId(UUID hostId, UUID artistProfileId);
    Optional<InquiryConversation> findByApplicationId(UUID applicationId);
}
