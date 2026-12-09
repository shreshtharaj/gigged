package com.gigged.backup;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(prefix = "gigged.backup", name = "enabled", havingValue = "true")
public class BackupScheduler {
    private final String scriptPath;
    private final Duration timeout;

    public BackupScheduler(
            Environment environment,
            @Value("${gigged.backup.script}") String scriptPath,
            @Value("${gigged.backup.timeout}") Duration timeout
    ) {
        requireConfigured(environment, "RESTIC_REPOSITORY");
        requireConfigured(environment, "RESTIC_PASSWORD");
        requireConfigured(environment, "GIGGED_BACKUP_RCLONE_CONFIG");
        if (timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("GIGGED_BACKUP_TIMEOUT must be a positive duration.");
        }
        this.scriptPath = scriptPath;
        this.timeout = timeout;
    }

    @Scheduled(cron = "${gigged.backup.cron}", zone = "UTC")
    public void runBackup() {
        Process process;
        try {
            process = new ProcessBuilder("sh", scriptPath).inheritIO().start();
        } catch (IOException exception) {
            throw new IllegalStateException("The scheduled backup script could not be started.", exception);
        }

        try {
            if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                process.destroy();
                if (!process.waitFor(5, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }
                throw new IllegalStateException("The scheduled backup exceeded its configured timeout.");
            }
            if (process.exitValue() != 0) {
                throw new IllegalStateException("The scheduled backup failed with exit code " + process.exitValue() + ".");
            }
        } catch (InterruptedException exception) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The scheduled backup was interrupted.", exception);
        }
    }

    private static void requireConfigured(Environment environment, String propertyName) {
        String value = environment.getProperty(propertyName);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(propertyName + " must be configured when scheduled backups are enabled.");
        }
    }
}
