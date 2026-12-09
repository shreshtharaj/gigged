package com.gigged.identity.auth;

import com.gigged.config.GiggedProperties;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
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
    void nonProductionCanGenerateEphemeralJwtSecret() {
        GiggedProperties properties = new GiggedProperties(
                null,
                new GiggedProperties.Jwt("", Duration.ofHours(1))
        );

        assertDoesNotThrow(() -> new JwtService(properties, new MockEnvironment()));
    }
}
