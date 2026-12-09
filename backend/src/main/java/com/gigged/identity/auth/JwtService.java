package com.gigged.identity.auth;

import com.gigged.config.GiggedProperties;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {
    private final SecretKey signingKey;
    private final Duration expiration;

    public JwtService(GiggedProperties properties, Environment environment) {
        String configuredSecret = properties.jwt().secret();
        Duration expiration = properties.jwt().expiration();
        byte[] keyBytes;
        if (configuredSecret == null || configuredSecret.isBlank()) {
            if (environment.acceptsProfiles(Profiles.of("production"))) {
                throw new IllegalStateException("GIGGED_JWT_SECRET must be configured in production.");
            }
            keyBytes = new byte[32];
            new SecureRandom().nextBytes(keyBytes);
        } else {
            keyBytes = Decoders.BASE64.decode(configuredSecret);
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expiration = expiration;
    }

    public String issue(UserAccount user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getId().toString())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiration)))
                .signWith(signingKey)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
    }

    public boolean isExpired(Claims claims) {
        return claims.getExpiration().toInstant().isBefore(Instant.now());
    }

    public UUID userId(Claims claims) {
        return UUID.fromString(claims.getSubject());
    }

    public String tokenId(Claims claims) {
        return claims.getId();
    }

    public Instant expiresAt(Claims claims) {
        return claims.getExpiration().toInstant();
    }

    public Role role(Claims claims) {
        return Role.valueOf(claims.get("role", String.class));
    }
}