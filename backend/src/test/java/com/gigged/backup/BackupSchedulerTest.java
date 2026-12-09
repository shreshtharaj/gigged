package com.gigged.backup;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BackupSchedulerTest {
    @Test
    void enabledBackupsRequireRepositoryCredentials() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("RESTIC_REPOSITORY", "rclone:drive:GiggedBackups/gigged-production")
                .withProperty("GIGGED_BACKUP_RCLONE_CONFIG", "[drive]\ntype = drive");

        assertThrows(IllegalStateException.class, () -> new BackupScheduler(
                environment,
                "/app/ops/backup.sh",
                Duration.ofHours(2)
        ));
    }

    @Test
    void enabledBackupsAcceptConfiguredCredentials() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("RESTIC_REPOSITORY", "rclone:drive:GiggedBackups/gigged-production")
                .withProperty("RESTIC_PASSWORD", "a-long-enough-test-password-for-restic")
                .withProperty("GIGGED_BACKUP_RCLONE_CONFIG", "[drive]\ntype = drive");

        assertDoesNotThrow(() -> new BackupScheduler(
                environment,
                "/app/ops/backup.sh",
                Duration.ofHours(2)
        ));
    }
}
