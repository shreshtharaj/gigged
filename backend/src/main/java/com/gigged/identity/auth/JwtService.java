package com.gigged.identity.auth;

import com.gigged.config.GiggedProperties;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {
    private final SecretKey signingKey;
    private final Duration expiration;

    @Autowired
    public JwtService(GiggedProperties properties, Environment environment) {
        this(properties, environment, defaultDevelopmentSecretPath());
    }

    JwtService(GiggedProperties properties, Environment environment, Path developmentSecretPath) {
        String configuredSecret = properties.jwt().secret();
        Duration expiration = properties.jwt().expiration();
        byte[] keyBytes;
        if (configuredSecret == null || configuredSecret.isBlank()) {
            if (environment.acceptsProfiles(Profiles.of("production"))) {
                throw new IllegalStateException("GIGGED_JWT_SECRET must be configured in production.");
            }
            keyBytes = loadOrCreateDevelopmentSecret(developmentSecretPath);
        } else {
            keyBytes = Decoders.BASE64.decode(configuredSecret);
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expiration = expiration;
    }

    private static Path defaultDevelopmentSecretPath() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            return Path.of(localAppData, "Gigged", "jwt.secret");
        }
        return Path.of(System.getProperty("user.home"), ".gigged", "jwt.secret");
    }

    private static byte[] loadOrCreateDevelopmentSecret(Path secretPath) {
        Path absolutePath = secretPath.toAbsolutePath();
        Path directory = absolutePath.getParent();
        try {
            Files.createDirectories(directory);
            if (Files.notExists(absolutePath)) {
                byte[] generated = new byte[32];
                new SecureRandom().nextBytes(generated);
                Path temporaryPath = Files.createTempFile(directory, "jwt-secret-", ".tmp");
                try {
                    Files.writeString(
                            temporaryPath,
                            Base64.getEncoder().encodeToString(generated),
                            StandardCharsets.US_ASCII,
                            StandardOpenOption.TRUNCATE_EXISTING,
                            StandardOpenOption.WRITE
                    );
                    try {
                        Files.move(temporaryPath, absolutePath);
                    } catch (FileAlreadyExistsException ignored) {
                        // Another local process created the persistent key first.
                    }
                } finally {
                    Files.deleteIfExists(temporaryPath);
                }
            }
            return Decoders.BASE64.decode(Files.readString(absolutePath, StandardCharsets.US_ASCII).trim());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load or create the local JWT signing key.", exception);
        }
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