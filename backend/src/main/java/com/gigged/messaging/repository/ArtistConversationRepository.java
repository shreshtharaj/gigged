package com.gigged.messaging.repository;

import com.gigged.messaging.model.ArtistConversation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ArtistConversationRepository extends JpaRepository<ArtistConversation, UUID> {
    Optional<ArtistConversation> findByArtistOneIdAndArtistTwoId(UUID artistOneId, UUID artistTwoId);

    Page<ArtistConversation> findByArtistOneIdOrArtistTwoId(UUID artistOneId, UUID artistTwoId, Pageable pageable);
}