package com.gigged.inquiry.model;

import com.gigged.artist.model.ArtistProfile;
import com.gigged.gig.model.GigApplication;
import com.gigged.gig.model.Gig;
import com.gigged.identity.model.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.OneToOne;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inquiry_conversations")
public class InquiryConversation {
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

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", unique = true)
    private GigApplication application;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected InquiryConversation() {
    }

    public InquiryConversation(UserAccount host, ArtistProfile artistProfile, Gig gig) {
        this.host = host;
        this.artistProfile = artistProfile;
        this.gig = gig;
    }

    public InquiryConversation(GigApplication application) {
        this.host = application.getGig().getHost();
        this.artistProfile = application.getArtistProfile();
        this.gig = application.getGig();
        this.application = application;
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
        return host.getId().equals(userId) || artistProfile.getOwner().getId().equals(userId);
    }

    public UUID getId() { return id; }
    public UserAccount getHost() { return host; }
    public ArtistProfile getArtistProfile() { return artistProfile; }
    public Gig getGig() { return gig; }
    public GigApplication getApplication() { return application; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
