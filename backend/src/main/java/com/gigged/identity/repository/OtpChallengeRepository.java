package com.gigged.identity.repository;

import com.gigged.identity.model.OtpChallenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OtpChallengeRepository extends JpaRepository<OtpChallenge, UUID> {
    Optional<OtpChallenge> findFirstByDestinationOrderByCreatedAtDesc(String destination);

    long countByDestinationAndCreatedAtAfter(String destination, Instant createdAt);

    Optional<OtpChallenge> findFirstByDestinationAndPurposeOrderByCreatedAtDesc(
            String destination,
            OtpChallenge.Purpose purpose
    );

    long countByDestinationAndPurposeAndCreatedAtAfter(
            String destination,
            OtpChallenge.Purpose purpose,
            Instant createdAt
    );

    long deleteByCreatedAtBefore(Instant createdAt);
}
