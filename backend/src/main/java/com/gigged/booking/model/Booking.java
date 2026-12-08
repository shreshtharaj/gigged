package com.gigged.booking.model;

import com.gigged.artist.model.ArtistProfile;
import com.gigged.gig.model.Gig;
import com.gigged.identity.model.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_id", nullable = false)
    private UserAccount host;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "artist_profile_id", nullable = false)
    private ArtistProfile artistProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gig_id")
    private Gig gig;

    @Column(nullable = false)
    private LocalDate eventDate;

    @Column(nullable = false, length = 200)
    private String location;

    @Column
    private Long proposedPricePaise;

    @Column(nullable = false, length = 10)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.REQUESTED;

    @Column(length = 1000)
    private String statusReason;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Booking() {
    }

    public Booking(UserAccount host, ArtistProfile artistProfile, Gig gig, LocalDate eventDate, String location, Long proposedPricePaise) {
        this.host = host;
        this.artistProfile = artistProfile;
        this.gig = gig;
        this.eventDate = eventDate;
        this.location = location;
        this.proposedPricePaise = proposedPricePaise;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UserAccount getHost() { return host; }
    public ArtistProfile getArtistProfile() { return artistProfile; }
    public Gig getGig() { return gig; }
    public LocalDate getEventDate() { return eventDate; }
    public String getLocation() { return location; }
    public Long getProposedPricePaise() { return proposedPricePaise; }
    public String getCurrency() { return currency; }
    public BookingStatus getStatus() { return status; }
    public String getStatusReason() { return statusReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setStatus(BookingStatus status, String reason) {
        this.status = status;
        this.statusReason = reason == null || reason.isBlank() ? null : reason.trim();
    }
}
