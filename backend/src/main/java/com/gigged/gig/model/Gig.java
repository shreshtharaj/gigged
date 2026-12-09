package com.gigged.gig.model;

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
@Table(name = "gigs")
public class Gig {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "host_id", nullable = false)
    private UserAccount host;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 100)
    private String eventType;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false)
    private LocalDate eventDate;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(nullable = false, length = 3000)
    private String description;

    @Column
    private Integer performanceDurationMinutes;

    @Column(length = 300)
    private String venueDetails;

    @Column(length = 1500)
    private String equipmentNotes;

    @Column(length = 1500)
    private String paymentTerms;

    @Column
    private LocalDate responseDeadline;

    @Column
    private Long budgetMinPaise;

    @Column
    private Long budgetMaxPaise;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GigStatus status = GigStatus.OPEN;

    @Column(nullable = false)
    private boolean hidden;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected Gig() {
    }

    public Gig(UserAccount host) {
        this.host = host;
    }

    public void updateDetails(
            String title,
            String eventType,
            String category,
            LocalDate eventDate,
            String city,
            String description,
            Integer performanceDurationMinutes,
            String venueDetails,
            String equipmentNotes,
            String paymentTerms,
            LocalDate responseDeadline,
            Long budgetMinPaise,
            Long budgetMaxPaise
    ) {
        this.title = title;
        this.eventType = eventType;
        this.category = category;
        this.eventDate = eventDate;
        this.city = city;
        this.description = description;
        this.performanceDurationMinutes = performanceDurationMinutes;
        this.venueDetails = venueDetails;
        this.equipmentNotes = equipmentNotes;
        this.paymentTerms = paymentTerms;
        this.responseDeadline = responseDeadline;
        this.budgetMinPaise = budgetMinPaise;
        this.budgetMaxPaise = budgetMaxPaise;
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
    public String getTitle() { return title; }
    public String getEventType() { return eventType; }
    public String getCategory() { return category; }
    public LocalDate getEventDate() { return eventDate; }
    public String getCity() { return city; }
    public String getDescription() { return description; }
    public Integer getPerformanceDurationMinutes() { return performanceDurationMinutes; }
    public String getVenueDetails() { return venueDetails; }
    public String getEquipmentNotes() { return equipmentNotes; }
    public String getPaymentTerms() { return paymentTerms; }
    public LocalDate getResponseDeadline() { return responseDeadline; }
    public Long getBudgetMinPaise() { return budgetMinPaise; }
    public Long getBudgetMaxPaise() { return budgetMaxPaise; }
    public GigStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }

    public void close() {
        status = GigStatus.CLOSED;
    }

    public void fill() {
        status = GigStatus.FILLED;
    }
}
