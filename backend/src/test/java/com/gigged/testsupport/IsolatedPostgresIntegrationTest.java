package com.gigged.testsupport;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;

@Import(TestOtpDeliveryConfiguration.class)
public abstract class IsolatedPostgresIntegrationTest {
    private static final String EXTERNAL_DATABASE_URL = System.getenv("GIGGED_TEST_DATABASE_URL");
    private static final PostgreSQLContainer<?> POSTGRES = EXTERNAL_DATABASE_URL == null || EXTERNAL_DATABASE_URL.isBlank()
            ? new PostgreSQLContainer<>("postgres:16-alpine")
            : null;

    static {
        if (POSTGRES != null) POSTGRES.start();
    }

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        if (POSTGRES != null) {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
            return;
        }
        registry.add("spring.datasource.url", () -> EXTERNAL_DATABASE_URL);
        registry.add("spring.datasource.username", () -> System.getenv("GIGGED_TEST_DATABASE_USERNAME"));
        registry.add("spring.datasource.password", () -> System.getenv("GIGGED_TEST_DATABASE_PASSWORD"));
    }
}
