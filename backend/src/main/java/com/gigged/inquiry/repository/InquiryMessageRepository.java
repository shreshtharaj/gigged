package com.gigged.inquiry.repository;

import com.gigged.inquiry.model.InquiryMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InquiryMessageRepository extends JpaRepository<InquiryMessage, UUID> {
    Page<InquiryMessage> findByConversationIdOrderBySentAtAsc(UUID conversationId, Pageable pageable);
}
