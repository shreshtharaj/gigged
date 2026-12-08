package com.gigged.booking.repository;

import com.gigged.booking.model.ArtistAvailabilityBlock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ArtistAvailabilityBlockRepository extends JpaRepository<ArtistAvailabilityBlock, UUID> {
    Optional<ArtistAvailabilityBlock> findByArtistProfileIdAndBlockedDate(UUID artistProfileId, LocalDate blockedDate);
    List<ArtistAvailabilityBlock> findByArtistProfileOwnerIdOrderByBlockedDateAsc(UUID ownerId);
    void deleteByArtistProfileIdAndBlockedDate(UUID artistProfileId, LocalDate blockedDate);
}
