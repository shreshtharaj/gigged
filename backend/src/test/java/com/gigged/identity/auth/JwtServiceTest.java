package com.gigged.identity.auth;

import com.gigged.config.GiggedProperties;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;

import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {
    @Test
    void productionRequiresConfiguredJwtSecret() {
        GiggedProperties properties = new GiggedProperties(
                null,
                new GiggedProperties.Jwt("", Duration.ofHours(1))
        );
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("production");

        assertThrows(IllegalStateException.class, () -> new JwtService(properties, environment));
    }

    @Test
    void nonProductionPersistsJwtSecretAcrossServiceInstances(@TempDir Path tempDirectory) {
        GiggedProperties properties = new GiggedProperties(
                null,
                new GiggedProperties.Jwt("", Duration.ofHours(1))
        );
        Path secretPath = tempDirectory.resolve("jwt.secret");
        MockEnvironment environment = new MockEnvironment();
        UUID userId = UUID.randomUUID();
        UserAccount user = new UserAccount("Local Test", "local-test@example.invalid", "unused", Role.ARTIST) {
            @Override
            public UUID getId() {
                return userId;
            }
        };

        String token = new JwtService(properties, environment, secretPath).issue(user);
        JwtService restartedService = new JwtService(properties, environment, secretPath);

        assertEquals(userId, restartedService.userId(restartedService.parse(token)));
    }
}
