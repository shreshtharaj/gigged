package com.gigged.booking.service;

import com.gigged.artist.model.ArtistProfile;
import com.gigged.artist.repository.ArtistProfileRepository;
import com.gigged.booking.api.BookingDtos;
import com.gigged.booking.model.ArtistAvailabilityBlock;
import com.gigged.booking.model.Booking;
import com.gigged.booking.model.BookingStatus;
import com.gigged.booking.model.BookingStatusHistory;
import com.gigged.booking.repository.ArtistAvailabilityBlockRepository;
import com.gigged.booking.repository.BookingRepository;
import com.gigged.booking.repository.BookingStatusHistoryRepository;
import com.gigged.common.error.ApiException;
import com.gigged.gig.model.Gig;
import com.gigged.gig.model.GigApplication;
import com.gigged.gig.repository.GigRepository;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class BookingService {
    private final BookingRepository bookingRepository;
    private final BookingStatusHistoryRepository historyRepository;
    private final ArtistAvailabilityBlockRepository availabilityRepository;
    private final ArtistProfileRepository profileRepository;
    private final GigRepository gigRepository;

    public BookingService(
            BookingRepository bookingRepository,
            BookingStatusHistoryRepository historyRepository,
            ArtistAvailabilityBlockRepository availabilityRepository,
            ArtistProfileRepository profileRepository,
            GigRepository gigRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.historyRepository = historyRepository;
        this.availabilityRepository = availabilityRepository;
        this.profileRepository = profileRepository;
        this.gigRepository = gigRepository;
    }

    @Transactional
    public BookingDtos.Response requestByHost(UserAccount host, BookingDtos.Request request) {
        requireRole(host, Role.HOST);
        validateRequest(request.eventDate(), request.location(), request.proposedPricePaise());

        ArtistProfile profile = profileRepository.findWithLockById(request.artistProfileId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Artist profile was not found."));

        Gig gig = null;
        if (request.gigId() != null) {
            gig = gigRepository.findById(request.gigId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GIG_NOT_FOUND", "Gig was not found."));
            if (!gig.getHost().getId().equals(host.getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "NOT_GIG_OWNER", "Only the gig host can request this booking.");
            }
        }

        Booking booking = new Booking(host, profile, gig, request.eventDate(), request.location().trim(), request.proposedPricePaise());
        Booking saved = bookingRepository.save(booking);
        historyRepository.save(new BookingStatusHistory(saved, BookingStatus.REQUESTED, null));
        return toResponse(saved);
    }

    @Transactional
    public BookingDtos.Response createFromAcceptedApplication(GigApplication application) {
        Gig gig = application.getGig();
        ArtistProfile profile = application.getArtistProfile();
        ArtistProfile lockedProfile = profileRepository.findWithLockById(profile.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Artist profile was not found."));

        ensureAvailable(lockedProfile, gig.getEventDate());
        Booking booking = new Booking(
                gig.getHost(),
                lockedProfile,
                gig,
                gig.getEventDate(),
                gig.getCity(),
                application.getQuotedPricePaise()
        );
        Booking saved = bookingRepository.save(booking);
        historyRepository.save(new BookingStatusHistory(saved, BookingStatus.REQUESTED, "Created from accepted gig application."));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.Response> hostBookings(UserAccount host) {
        requireRole(host, Role.HOST);
        return bookingRepository.findByHostIdOrderByEventDateAsc(host.getId()).stream()
                .map(BookingService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.Response> artistBookings(UserAccount artist) {
        requireRole(artist, Role.ARTIST);
        return bookingRepository.findByArtistProfileOwnerIdOrderByEventDateAsc(artist.getId()).stream()
                .map(BookingService::toResponse)
                .toList();
    }

    @Transactional
    public BookingDtos.Response updateStatusAsArtist(UUID bookingId, UserAccount artist, BookingStatus nextStatus, String reason) {
        requireRole(artist, Role.ARTIST);
        Booking booking = findBooking(bookingId);
        if (!booking.getArtistProfile().getOwner().getId().equals(artist.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ARTIST", "Only the booked artist can manage this booking.");
        }

        if (nextStatus == BookingStatus.ACCEPTED || nextStatus == BookingStatus.DECLINED) {
            if (booking.getStatus() != BookingStatus.REQUESTED) {
                throw invalidTransition(booking, nextStatus);
            }
            if (nextStatus == BookingStatus.ACCEPTED) {
                acceptAtomically(booking);
            } else {
                transition(booking, nextStatus, reason);
            }
        } else if (nextStatus == BookingStatus.CANCELLED) {
            if (booking.getStatus() != BookingStatus.REQUESTED && booking.getStatus() != BookingStatus.ACCEPTED) {
                throw invalidTransition(booking, nextStatus);
            }
            transition(booking, nextStatus, reason);
        } else if (nextStatus == BookingStatus.COMPLETED) {
            if (booking.getStatus() != BookingStatus.ACCEPTED) {
                throw invalidTransition(booking, nextStatus);
            }
            transition(booking, nextStatus, reason);
        } else {
            throw invalidTransition(booking, nextStatus);
        }
        return toResponse(bookingRepository.save(booking));
    }

    @Transactional
    public BookingDtos.Response updateStatusAsHost(UUID bookingId, UserAccount host, BookingStatus nextStatus, String reason) {
        requireRole(host, Role.HOST);
        Booking booking = findBooking(bookingId);
        if (!booking.getHost().getId().equals(host.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_HOST", "Only the booking host can manage this booking.");
        }

        if (nextStatus == BookingStatus.CANCELLED) {
            if (booking.getStatus() != BookingStatus.REQUESTED && booking.getStatus() != BookingStatus.ACCEPTED) {
                throw invalidTransition(booking, nextStatus);
            }
            transition(booking, nextStatus, reason);
        } else if (nextStatus == BookingStatus.COMPLETED) {
            if (booking.getStatus() != BookingStatus.ACCEPTED) {
                throw invalidTransition(booking, nextStatus);
            }
            transition(booking, nextStatus, reason);
        } else if (nextStatus == BookingStatus.EXPIRED) {
            if (booking.getStatus() != BookingStatus.REQUESTED) {
                throw invalidTransition(booking, nextStatus);
            }
            transition(booking, nextStatus, reason);
        } else {
            throw invalidTransition(booking, nextStatus);
        }
        return toResponse(bookingRepository.save(booking));
    }

    @Transactional
    public BookingDtos.AvailabilityResponse block(UserAccount artist, LocalDate date) {
        requireRole(artist, Role.ARTIST);
        validateFutureDate(date);
        ArtistProfile profile = profileRepository.findByOwnerId(artist.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Create an artist profile first."));

        if (!bookingRepository.findByArtistProfileIdAndEventDateAndStatus(profile.getId(), date, BookingStatus.ACCEPTED).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "DATE_HAS_ACCEPTED_BOOKING", "A date with an accepted booking cannot be blocked.");
        }
        if (availabilityRepository.findByArtistProfileIdAndBlockedDate(profile.getId(), date).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "DATE_ALREADY_BLOCKED", "This date is already blocked.");
        }
        ArtistAvailabilityBlock saved = availabilityRepository.save(new ArtistAvailabilityBlock(profile, date));
        return new BookingDtos.AvailabilityResponse(saved.getId(), saved.getBlockedDate());
    }

    @Transactional
    public void unblock(UserAccount artist, LocalDate date) {
        requireRole(artist, Role.ARTIST);
        ArtistProfile profile = profileRepository.findByOwnerId(artist.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Create an artist profile first."));
        availabilityRepository.deleteByArtistProfileIdAndBlockedDate(profile.getId(), date);
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.AvailabilityResponse> availability(UserAccount artist) {
        requireRole(artist, Role.ARTIST);
        return availabilityRepository.findByArtistProfileOwnerIdOrderByBlockedDateAsc(artist.getId()).stream()
                .map(block -> new BookingDtos.AvailabilityResponse(block.getId(), block.getBlockedDate()))
                .toList();
    }

    private void acceptAtomically(Booking booking) {
        ArtistProfile lockedProfile = profileRepository.findWithLockById(booking.getArtistProfile().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PROFILE_NOT_FOUND", "Artist profile was not found."));
        ensureAvailable(lockedProfile, booking.getEventDate());
        transition(booking, BookingStatus.ACCEPTED, "Accepted by artist.");
    }

    private void ensureAvailable(ArtistProfile profile, LocalDate date) {
        validateFutureDate(date);
        if (availabilityRepository.findByArtistProfileIdAndBlockedDate(profile.getId(), date).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "DATE_BLOCKED", "The artist has blocked this date.");
        }
        if (bookingRepository.existsByArtistProfileIdAndEventDateAndStatus(profile.getId(), date, BookingStatus.ACCEPTED)) {
            throw new ApiException(HttpStatus.CONFLICT, "DATE_CONFLICT", "The artist already has an accepted booking on this date.");
        }
    }

    private void transition(Booking booking, BookingStatus status, String reason) {
        booking.setStatus(status, reason);
        historyRepository.save(new BookingStatusHistory(booking, status, reason));
    }

    private Booking findBooking(UUID bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking was not found."));
    }

    private void validateRequest(LocalDate date, String location, Long price) {
        validateFutureDate(date);
        if (location == null || location.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_LOCATION", "Location is required.");
        }
        if (price != null && price < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PRICE", "Price cannot be negative.");
        }
    }

    private static void validateFutureDate(LocalDate date) {
        if (date == null || date.isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_EVENT_DATE", "Event date must be today or in the future.");
        }
    }

    private static void requireRole(UserAccount user, Role role) {
        if (user.getRole() != role) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ROLE_REQUIRED", "Only " + role.name().toLowerCase() + " accounts can perform this action.");
        }
    }

    private static ApiException invalidTransition(Booking booking, BookingStatus nextStatus) {
        return new ApiException(
                HttpStatus.CONFLICT,
                "INVALID_STATUS_TRANSITION",
                "Cannot change booking from " + booking.getStatus() + " to " + (nextStatus == null ? "null" : nextStatus) + "."
        );
    }

    public static BookingDtos.Response toResponse(Booking booking) {
        return new BookingDtos.Response(
                booking.getId(),
                booking.getHost().getId(),
                booking.getArtistProfile().getId(),
                booking.getArtistProfile().getDisplayName(),
                booking.getGig() == null ? null : booking.getGig().getId(),
                booking.getEventDate(),
                booking.getLocation(),
                booking.getProposedPricePaise(),
                booking.getCurrency(),
                booking.getStatus(),
                booking.getStatusReason(),
                booking.getCreatedAt(),
                booking.getUpdatedAt()
        );
    }
}
