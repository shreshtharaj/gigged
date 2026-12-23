package com.gigged.feed.model;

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

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "feed_stories")
public class FeedStory {
    private static final Duration STORY_LIFETIME = Duration.ofHours(24);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private UserAccount author;

    @Column(name = "media_key", nullable = false, length = 100)
    private String mediaKey;

    @Column(name = "media_type", nullable = false, length = 100)
    private String mediaType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;

    protected FeedStory() {
    }

    public FeedStory(UserAccount author, String mediaKey, String mediaType) {
        this.author = author;
        this.mediaKey = mediaKey;
        this.mediaType = mediaType;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        expiresAt = createdAt.plus(STORY_LIFETIME);
    }

    public UUID getId() { return id; }
    public UserAccount getAuthor() { return author; }
    public String getMediaKey() { return mediaKey; }
    public String getMediaType() { return mediaType; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
}
