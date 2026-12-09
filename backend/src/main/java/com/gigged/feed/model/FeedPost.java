package com.gigged.feed.model;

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

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "feed_posts")
public class FeedPost {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private UserAccount author;

    @Column(nullable = false, length = 2000)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "post_type", nullable = false, length = 20)
    private FeedPostType type;

    @Column(name = "event_date")
    private LocalDate eventDate;

    @Column(name = "media_url", length = 500)
    private String mediaUrl;

    @Column(name = "media_type", length = 100)
    private String mediaType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected FeedPost() {
    }

    public FeedPost(UserAccount author, String content, FeedPostType type, LocalDate eventDate) {
        this.author = author;
        this.content = content;
        this.type = type;
        this.eventDate = eventDate;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public void attachMedia(String mediaUrl, String mediaType) {
        this.mediaUrl = mediaUrl;
        this.mediaType = mediaType;
    }

    public UUID getId() { return id; }
    public UserAccount getAuthor() { return author; }
    public String getContent() { return content; }
    public FeedPostType getType() { return type; }
    public LocalDate getEventDate() { return eventDate; }
    public String getMediaUrl() { return mediaUrl; }
    public String getMediaType() { return mediaType; }
    public Instant getCreatedAt() { return createdAt; }
}
