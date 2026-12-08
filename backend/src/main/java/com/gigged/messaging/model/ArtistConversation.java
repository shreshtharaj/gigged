package com.gigged.messaging.model;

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
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "artist_conversations", uniqueConstraints = @UniqueConstraint(columnNames = {"artist_one_id", "artist_two_id"}))
public class ArtistConversation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "artist_one_id", nullable = false)
    private UserAccount artistOne;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "artist_two_id", nullable = false)
    private UserAccount artistTwo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CollaborationPurpose purpose;

    @Column(length = 80)
    private String roleSought;

    @Column(length = 80)
    private String preferredStyle;

    @Column
    private LocalDate proposedDate;

    @Column(length = 100)
    private String city;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ArtistConversation() {
    }

    public ArtistConversation(
            UserAccount artistOne,
            UserAccount artistTwo,
            CollaborationPurpose purpose,
            String roleSought,
            String preferredStyle,
            LocalDate proposedDate,
            String city
    ) {
        this.artistOne = artistOne;
        this.artistTwo = artistTwo;
        this.purpose = purpose;
        this.roleSought = roleSought;
        this.preferredStyle = preferredStyle;
        this.proposedDate = proposedDate;
        this.city = city;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    public void touch() {
        updatedAt = Instant.now();
    }

    public boolean includes(UUID userId) {
        return artistOne.getId().equals(userId) || artistTwo.getId().equals(userId);
    }

    public UserAccount otherArtist(UUID userId) {
        if (artistOne.getId().equals(userId)) return artistTwo;
        if (artistTwo.getId().equals(userId)) return artistOne;
        return null;
    }

    public UUID getId() { return id; }
    public UserAccount getArtistOne() { return artistOne; }
    public UserAccount getArtistTwo() { return artistTwo; }
    public CollaborationPurpose getPurpose() { return purpose; }
    public String getRoleSought() { return roleSought; }
    public String getPreferredStyle() { return preferredStyle; }
    public LocalDate getProposedDate() { return proposedDate; }
    public String getCity() { return city; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}