package com.gigged.config;

import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import com.gigged.identity.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class AdminAccountBootstrap implements ApplicationRunner {
    private final String configuredEmail;
    private final String configuredPassword;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminAccountBootstrap(
            @Value("${gigged.bootstrap-admin.email:}") String configuredEmail,
            @Value("${gigged.bootstrap-admin.password:}") String configuredPassword,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.configuredEmail = configuredEmail;
        this.configuredPassword = configuredPassword;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (configuredEmail.isBlank() && configuredPassword.isBlank()) return;
        if (configuredEmail.isBlank() || configuredPassword.length() < 16) {
            throw new IllegalStateException("Set both GIGGED_ADMIN_EMAIL and a GIGGED_ADMIN_PASSWORD of at least 16 characters.");
        }

        String email = configuredEmail.trim().toLowerCase(Locale.ROOT);
        userRepository.findByEmail(email).ifPresentOrElse(existing -> {
            if (existing.getRole() != Role.ADMIN) {
                throw new IllegalStateException("Bootstrap admin email already belongs to a non-admin account.");
            }
        }, () -> userRepository.saveAndFlush(new UserAccount(
                "Platform Admin",
                email,
                passwordEncoder.encode(configuredPassword),
                Role.ADMIN
        )));
    }
}