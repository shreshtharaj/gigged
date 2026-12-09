package com.gigged.gig.repository;

import com.gigged.gig.model.GigApplication;
import com.gigged.gig.model.GigApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GigApplicationRepository extends JpaRepository<GigApplication, UUID> {
    List<GigApplication> findByGigIdOrderByCreatedAtAsc(UUID gigId);
    List<GigApplication> findByArtistProfileOwnerIdOrderByCreatedAtDesc(UUID ownerId);
    Optional<GigApplication> findByGigIdAndArtistProfileOwnerIdAndStatus(UUID gigId, UUID ownerId, GigApplicationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select application from GigApplication application where application.id = :applicationId")
    Optional<GigApplication> findWithLockById(@Param("applicationId") UUID applicationId);
}
