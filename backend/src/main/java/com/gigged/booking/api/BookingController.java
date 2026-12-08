package com.gigged.booking.api;

import com.gigged.booking.model.BookingStatus;
import com.gigged.booking.service.BookingService;
import com.gigged.identity.model.UserAccount;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/host/bookings")
    @PreAuthorize("hasRole('HOST')")
    public BookingDtos.Response request(
            @AuthenticationPrincipal UserAccount user,
            @Valid @RequestBody BookingDtos.Request request
    ) {
        return bookingService.requestByHost(user, request);
    }

    @GetMapping("/host/bookings")
    @PreAuthorize("hasRole('HOST')")
    public List<BookingDtos.Response> hostBookings(@AuthenticationPrincipal UserAccount user) {
        return bookingService.hostBookings(user);
    }

    @GetMapping("/artist/bookings")
    @PreAuthorize("hasRole('ARTIST')")
    public List<BookingDtos.Response> artistBookings(@AuthenticationPrincipal UserAccount user) {
        return bookingService.artistBookings(user);
    }

    @PatchMapping("/artist/bookings/{bookingId}")
    @PreAuthorize("hasRole('ARTIST')")
    public BookingDtos.Response artistStatus(
            @PathVariable UUID bookingId,
            @AuthenticationPrincipal UserAccount user,
            @RequestParam BookingStatus status,
            @Valid @RequestBody(required = false) BookingDtos.StatusRequest request
    ) {
        return bookingService.updateStatusAsArtist(bookingId, user, status, request == null ? null : request.reason());
    }

    @PatchMapping("/host/bookings/{bookingId}")
    @PreAuthorize("hasRole('HOST')")
    public BookingDtos.Response hostStatus(
            @PathVariable UUID bookingId,
            @AuthenticationPrincipal UserAccount user,
            @RequestParam BookingStatus status,
            @Valid @RequestBody(required = false) BookingDtos.StatusRequest request
    ) {
        return bookingService.updateStatusAsHost(bookingId, user, status, request == null ? null : request.reason());
    }

    @GetMapping("/artist/availability")
    @PreAuthorize("hasRole('ARTIST')")
    public List<BookingDtos.AvailabilityResponse> availability(@AuthenticationPrincipal UserAccount user) {
        return bookingService.availability(user);
    }

    @PostMapping("/artist/availability")
    @PreAuthorize("hasRole('ARTIST')")
    public BookingDtos.AvailabilityResponse block(
            @AuthenticationPrincipal UserAccount user,
            @RequestParam LocalDate date
    ) {
        return bookingService.block(user, date);
    }

    @DeleteMapping("/artist/availability")
    @PreAuthorize("hasRole('ARTIST')")
    public void unblock(
            @AuthenticationPrincipal UserAccount user,
            @RequestParam LocalDate date
    ) {
        bookingService.unblock(user, date);
    }
}
