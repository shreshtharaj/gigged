package com.gigged.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "gigged")
public record GiggedProperties(Cors cors, Jwt jwt) {
    public record Cors(String allowedOrigin) {
    }

    public record Jwt(String secret, Duration expiration) {
    }
}