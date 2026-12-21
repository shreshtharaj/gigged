package com.gigged.artist.model;

import com.gigged.identity.model.UserAccount;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "artist_profiles", uniqueConstraints = @UniqueConstraint(columnNames = "user_id"))
public class ArtistProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private UserAccount owner;

    @Column(nullable = false, length = 100)
    private String displayName;

    @Column(nullable = false, length = 30)
    private String username;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 1500)
    private String bio;

    @Column
    private Long startingPricePaise;

    @ElementCollection
    @CollectionTable(name = "artist_profile_genres", joinColumns = @JoinColumn(name = "profile_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "genre", nullable = false, length = 80)
    private List<String> genres = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "artist_profile_instruments", joinColumns = @JoinColumn(name = "profile_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "instrument", nullable = false, length = 80)
    private List<String> instruments = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "artist_profile_roles_sought", joinColumns = @JoinColumn(name = "profile_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "role_name", nullable = false, length = 80)
    private List<String> rolesSeeking = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "artist_profile_styles_sought", joinColumns = @JoinColumn(name = "profile_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "style", nullable = false, length = 80)
    private List<String> preferredStyles = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "artist_profile_sample_links", joinColumns = @JoinColumn(name = "profile_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "sample_link", nullable = false, length = 500)
    private List<String> sampleLinks = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "artist_profile_available_dates", joinColumns = @JoinColumn(name = "profile_id"))
    @OrderColumn(name = "display_order")
    @Column(name = "available_date", nullable = false)
    private List<LocalDate> availableDates = new ArrayList<>();

    @Column(nullable = false)
    private boolean openToCollaboration;

    @Column(length = 100)
    private String collaborationCity;

    @Column
    private Integer travelRadiusKm;

    @Column(length = 500)
    private String collaborationNote;

    @Column(nullable = false)
    private boolean hidden;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ArtistProfile() {
    }

    public ArtistProfile(UserAccount owner) {
        this.owner = owner;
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

    public void updateDetails(
            String username,
            String displayName,
            String category,
            String city,
            String bio,
            Long startingPricePaise,
            List<String> genres,
            List<String> instruments,
            List<String> rolesSeeking,
            List<String> preferredStyles,
            List<String> sampleLinks,
            List<LocalDate> availableDates,
            boolean openToCollaboration,
            String collaborationCity,
            Integer travelRadiusKm,
            String collaborationNote
    ) {
        this.username = username;
        this.displayName = displayName;
        this.category = category;
        this.city = city;
        this.bio = bio;
        this.startingPricePaise = startingPricePaise;
        this.genres = new ArrayList<>(genres);
        this.instruments = new ArrayList<>(instruments);
        this.rolesSeeking = new ArrayList<>(rolesSeeking);
        this.preferredStyles = new ArrayList<>(preferredStyles);
        this.sampleLinks = new ArrayList<>(sampleLinks);
        this.availableDates = new ArrayList<>(availableDates);
        this.openToCollaboration = openToCollaboration;
        this.collaborationCity = collaborationCity;
        this.travelRadiusKm = travelRadiusKm;
        this.collaborationNote = collaborationNote;
    }

    public UUID getId() { return id; }
    public UserAccount getOwner() { return owner; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getCategory() { return category; }
    public String getCity() { return city; }
    public String getBio() { return bio; }
    public Long getStartingPricePaise() { return startingPricePaise; }
    public List<String> getGenres() { return List.copyOf(genres); }
    public List<String> getInstruments() { return List.copyOf(instruments); }
    public List<String> getRolesSeeking() { return List.copyOf(rolesSeeking); }
    public List<String> getPreferredStyles() { return List.copyOf(preferredStyles); }
    public List<String> getSampleLinks() { return List.copyOf(sampleLinks); }
    public List<LocalDate> getAvailableDates() { return List.copyOf(availableDates); }
    public boolean isOpenToCollaboration() { return openToCollaboration; }
    public String getCollaborationCity() { return collaborationCity; }
    public Integer getTravelRadiusKm() { return travelRadiusKm; }
    public String getCollaborationNote() { return collaborationNote; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}