package com.gigged.media;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.net.URI;

@Configuration
@ConditionalOnProperty(name = "gigged.storage.enabled", havingValue = "true")
public class RailwayBucketConfiguration {
    @Bean(destroyMethod = "close")
    S3Client s3Client(
            @Value("${gigged.storage.endpoint}") String endpoint,
            @Value("${gigged.storage.region:auto}") String region,
            @Value("${gigged.storage.bucket:}") String bucket,
            @Value("${gigged.storage.access-key-id}") String accessKeyId,
            @Value("${gigged.storage.secret-access-key}") String secretAccessKey
    ) {
        if (endpoint.isBlank() || region.isBlank() || bucket.isBlank()
                || accessKeyId.isBlank() || secretAccessKey.isBlank()) {
            throw new IllegalStateException("All Railway bucket connection settings must be configured when object storage is enabled.");
        }
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKeyId, secretAccessKey)))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(false)
                        .build())
                .build();
    }
}
