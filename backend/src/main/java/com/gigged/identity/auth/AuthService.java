package com.gigged.identity.auth;

import com.gigged.common.error.ApiException;
import com.gigged.identity.model.RevokedToken;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import com.gigged.identity.repository.RevokedTokenRepository;
import com.gigged.identity.repository.UserRepository;
import io.jsonwebtoken.Claims;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            RevokedTokenRepository revokedTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw accountConflict();
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Password must be no more than 72 bytes.");
        }

        Role role;
        try {
            role = Role.valueOf(request.role().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Role must be HOST or ARTIST.");
        }
        if (role == Role.ADMIN) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_REQUEST",
                    "Public registration is limited to HOST and ARTIST accounts."
            );
        }

        UserAccount user = new UserAccount(
                request.name().trim(),
                email,
                passwordEncoder.encode(request.password()),
                role
        );
        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw accountConflict();
        }
        return authResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        UserAccount user = userRepository.findByEmail(normalizeEmail(request.email()))
                .filter(account -> passwordEncoder.matches(request.password(), account.getPassword()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "INVALID_CREDENTIALS",
                        "Email or password is incorrect."
                ));
        return authResponse(user);
    }

    @Transactional
    public void logout(String token) {
        Claims claims = jwtService.parse(token);
        String tokenId = jwtService.tokenId(claims);
        if (!revokedTokenRepository.existsById(tokenId)) {
            revokedTokenRepository.save(new RevokedToken(tokenId, jwtService.expiresAt(claims)));
        }
    }

    private AuthDtos.AuthResponse authResponse(UserAccount user) {
        return new AuthDtos.AuthResponse(
                jwtService.issue(user),
                "Bearer",
                new AuthDtos.UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getCreatedAt(), user.getProfileImageUrl())
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ApiException accountConflict() {
        return new ApiException(
                HttpStatus.CONFLICT,
                "ACCOUNT_EXISTS",
                "An account with this email already exists."
        );
    }
}