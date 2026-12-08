package com.gigged.messaging.repository;

import com.gigged.messaging.model.ArtistMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ArtistMessageRepository extends JpaRepository<ArtistMessage, UUID> {
    Page<ArtistMessage> findByConversationIdOrderBySentAtAsc(UUID conversationId, Pageable pageable);
}