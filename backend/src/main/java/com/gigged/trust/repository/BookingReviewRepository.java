package com.gigged.trust.repository;

import com.gigged.trust.model.BookingReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingReviewRepository extends JpaRepository<BookingReview, UUID> {
    Optional<BookingReview> findByBookingId(UUID bookingId);
    List<BookingReview> findByBookingArtistProfileIdOrderByCreatedAtDesc(UUID artistProfileId);
}
