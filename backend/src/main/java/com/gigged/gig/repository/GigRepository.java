package com.gigged.gig.repository;

import com.gigged.gig.model.Gig;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface GigRepository extends JpaRepository<Gig, UUID>, JpaSpecificationExecutor<Gig> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select gig from Gig gig where gig.id = :gigId")
    Optional<Gig> findWithLockById(@Param("gigId") UUID gigId);
}
