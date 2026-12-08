package com.gigged.booking.repository;

import com.gigged.booking.model.Booking;
import com.gigged.booking.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {
    boolean existsByArtistProfileIdAndEventDateAndStatus(UUID artistProfileId, LocalDate eventDate, BookingStatus status);
    List<Booking> findByHostIdOrderByEventDateAsc(UUID hostId);
    List<Booking> findByArtistProfileOwnerIdOrderByEventDateAsc(UUID ownerId);
    List<Booking> findByArtistProfileIdAndEventDateAndStatus(UUID artistProfileId, LocalDate eventDate, BookingStatus status);
}
