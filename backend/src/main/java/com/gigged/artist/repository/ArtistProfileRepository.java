package com.gigged.artist.repository;

import com.gigged.artist.model.ArtistProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ArtistProfileRepository extends JpaRepository<ArtistProfile, UUID>, JpaSpecificationExecutor<ArtistProfile> {
    Optional<ArtistProfile> findByOwnerId(UUID ownerId);
    Optional<ArtistProfile> findByUsernameIgnoreCase(String username);
    List<ArtistProfile> findByOwnerIdIn(Collection<UUID> ownerIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ArtistProfile> findWithLockById(UUID id);
}