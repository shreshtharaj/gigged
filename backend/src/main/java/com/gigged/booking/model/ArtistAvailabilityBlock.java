package com.gigged.booking.model;

import com.gigged.artist.model.ArtistProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "artist_availability_blocks", uniqueConstraints = @UniqueConstraint(columnNames = {"artist_profile_id", "blocked_date"}))
public class ArtistAvailabilityBlock {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "artist_profile_id", nullable = false)
    private ArtistProfile artistProfile;

    @Column(name = "blocked_date", nullable = false)
    private LocalDate blockedDate;

    protected ArtistAvailabilityBlock() {
    }

    public ArtistAvailabilityBlock(ArtistProfile artistProfile, LocalDate blockedDate) {
        this.artistProfile = artistProfile;
        this.blockedDate = blockedDate;
    }

    public UUID getId() { return id; }
    public ArtistProfile getArtistProfile() { return artistProfile; }
    public LocalDate getBlockedDate() { return blockedDate; }
}
