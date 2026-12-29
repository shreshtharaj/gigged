package com.gigged.identity.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "otp_challenges")
public class OtpChallenge {
    public enum Purpose {
        REGISTER,
        LOGIN
    }

    public enum Channel {
        EMAIL,
        SMS
    }

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Purpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Channel channel;

    @Column(nullable = false, length = 254)
    private String destination;

    @Column(name = "code_hash", length = 100)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private boolean consumed;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "registration_name", length = 100)
    private String registrationName;

    @Column(name = "registration_email", length = 254)
    private String registrationEmail;

    @Column(name = "registration_phone_number", length = 16)
    private String registrationPhoneNumber;

    @Column(name = "registration_password_hash", length = 255)
    private String registrationPasswordHash;

    @Column(name = "registration_role", length = 20)
    private String registrationRole;

    protected OtpChallenge() {
    }

    public OtpChallenge(
            Purpose purpose,
            Channel channel,
            String destination,
            String codeHash,
            Instant expiresAt,
            UUID userId,
            String registrationName,
            String registrationEmail,
            String registrationPhoneNumber,
            String registrationPasswordHash,
            String registrationRole
    ) {
        this.id = UUID.randomUUID();
        this.purpose = purpose;
        this.channel = channel;
        this.destination = destination;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.userId = userId;
        this.registrationName = registrationName;
        this.registrationEmail = registrationEmail;
        this.registrationPhoneNumber = registrationPhoneNumber;
        this.registrationPasswordHash = registrationPasswordHash;
        this.registrationRole = registrationRole;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Purpose getPurpose() { return purpose; }
    public Channel getChannel() { return channel; }
    public String getDestination() { return destination; }
    public String getCodeHash() { return codeHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public int getAttempts() { return attempts; }
    public boolean isConsumed() { return consumed; }
    public UUID getUserId() { return userId; }
    public String getRegistrationName() { return registrationName; }
    public String getRegistrationEmail() { return registrationEmail; }
    public String getRegistrationPhoneNumber() { return registrationPhoneNumber; }
    public String getRegistrationPasswordHash() { return registrationPasswordHash; }
    public String getRegistrationRole() { return registrationRole; }

    public void recordFailedAttempt() {
        attempts++;
    }

    public void markConsumed() {
        consumed = true;
    }
}
