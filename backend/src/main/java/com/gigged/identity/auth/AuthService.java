package com.gigged.identity.auth;

import com.gigged.common.error.ApiException;
import com.gigged.identity.model.OtpChallenge;
import com.gigged.identity.model.RevokedToken;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import com.gigged.identity.repository.OtpChallengeRepository;
import com.gigged.identity.repository.RevokedTokenRepository;
import com.gigged.identity.repository.UserRepository;
import io.jsonwebtoken.Claims;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class AuthService {
    private static final Duration OTP_LIFETIME = Duration.ofMinutes(5);
    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(30);
    private static final Duration RATE_LIMIT_WINDOW = Duration.ofHours(1);
    private static final int MAX_REQUESTS_PER_HOUR = 5;
    private static final int MAX_VERIFY_ATTEMPTS = 5;
    private static final Pattern E164_PHONE = Pattern.compile("^\\+[1-9][0-9]{7,14}$");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final OtpChallengeRepository otpChallengeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailOtpDeliveryService emailOtpDeliveryService;
    private final SmsOtpDeliveryService smsOtpDeliveryService;

    public AuthService(
            UserRepository userRepository,
            RevokedTokenRepository revokedTokenRepository,
            OtpChallengeRepository otpChallengeRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            EmailOtpDeliveryService emailOtpDeliveryService,
            SmsOtpDeliveryService smsOtpDeliveryService
    ) {
        this.userRepository = userRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.otpChallengeRepository = otpChallengeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailOtpDeliveryService = emailOtpDeliveryService;
        this.smsOtpDeliveryService = smsOtpDeliveryService;
    }

    @Transactional
    public AuthDtos.OtpChallengeResponse register(AuthDtos.RegisterRequest request) {
        String email = normalizeEmail(request.email());
        String phoneNumber = request.phoneNumber() == null || request.phoneNumber().isBlank()
                ? null
                : normalizePhone(request.phoneNumber());
        OtpChallenge.Channel channel = parseChannel(request.channel());
        if (channel == OtpChallenge.Channel.SMS && phoneNumber == null) {
            throw invalidRequest("Enter a phone number to verify by SMS.");
        }
        if (userRepository.existsByEmail(email)) throw accountConflict();
        if (phoneNumber != null && userRepository.existsByPhoneNumber(phoneNumber)) {
            throw new ApiException(HttpStatus.CONFLICT, "PHONE_NUMBER_EXISTS", "That phone number is already linked to an account.");
        }
        validatePassword(request.password());
        Role role = parseRole(request.role());

        String destination = channel == OtpChallenge.Channel.EMAIL ? email : phoneNumber;
        OtpChallenge challenge = new OtpChallenge(
                OtpChallenge.Purpose.REGISTER,
                channel,
                destination,
                null,
                Instant.now().plus(OTP_LIFETIME),
                null,
                request.name().trim(),
                email,
                phoneNumber,
                passwordEncoder.encode(request.password()),
                role.name()
        );
        String code = channel == OtpChallenge.Channel.EMAIL ? generateCode() : null;
        challenge = dispatchAndSave(challenge, code);
        return challengeResponse(challenge);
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
    public AuthDtos.OtpChallengeResponse requestLoginOtp(AuthDtos.OtpRequest request) {
        OtpChallenge.Channel channel = parseChannel(request.channel());
        String destination;
        UserAccount user;
        if (channel == OtpChallenge.Channel.EMAIL) {
            destination = normalizeEmail(request.identifier());
            user = userRepository.findByEmail(destination)
                    .filter(UserAccount::isEmailVerified)
                    .orElse(null);
        } else {
            destination = normalizePhone(request.identifier());
            user = userRepository.findByPhoneNumber(destination)
                    .filter(UserAccount::isPhoneVerified)
                    .orElse(null);
        }

        if (user == null) {
            return new AuthDtos.OtpChallengeResponse(
                    UUID.randomUUID().toString(),
                    channel,
                    maskDestination(destination, channel),
                    OtpChallenge.Purpose.LOGIN
            );
        }

        OtpChallenge challenge = new OtpChallenge(
                OtpChallenge.Purpose.LOGIN,
                channel,
                destination,
                null,
                Instant.now().plus(OTP_LIFETIME),
                user.getId(),
                null,
                null,
                null,
                null,
                null
        );
        String code = channel == OtpChallenge.Channel.EMAIL ? generateCode() : null;
        challenge = dispatchAndSave(challenge, code);
        return challengeResponse(challenge);
    }

    @Transactional(noRollbackFor = InvalidOtpException.class)
    public AuthDtos.AuthResponse verifyOtp(AuthDtos.OtpVerifyRequest request) {
        OtpChallenge challenge = otpChallengeRepository.findById(request.verificationId())
                .orElseThrow(InvalidOtpException::new);
        if (challenge.isConsumed()
                || challenge.getExpiresAt().isBefore(Instant.now())
                || challenge.getAttempts() >= MAX_VERIFY_ATTEMPTS) {
            throw new InvalidOtpException();
        }

        boolean valid = challenge.getChannel() == OtpChallenge.Channel.EMAIL
                ? passwordEncoder.matches(request.code(), challenge.getCodeHash())
                : smsOtpDeliveryService.verifyCode(challenge.getDestination(), request.code());
        if (!valid) {
            challenge.recordFailedAttempt();
            otpChallengeRepository.save(challenge);
            throw new InvalidOtpException();
        }

        UserAccount user;
        if (challenge.getPurpose() == OtpChallenge.Purpose.REGISTER) {
            user = createVerifiedAccount(challenge);
        } else {
            user = userRepository.findById(challenge.getUserId())
                    .orElseThrow(InvalidOtpException::new);
        }
        challenge.markConsumed();
        otpChallengeRepository.save(challenge);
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

    private UserAccount createVerifiedAccount(OtpChallenge challenge) {
        if (userRepository.existsByEmail(challenge.getRegistrationEmail())
                || (challenge.getRegistrationPhoneNumber() != null
                && userRepository.existsByPhoneNumber(challenge.getRegistrationPhoneNumber()))) {
            throw accountConflict();
        }
        Role role = Role.valueOf(challenge.getRegistrationRole());
        UserAccount user = new UserAccount(
                challenge.getRegistrationName(),
                challenge.getRegistrationEmail(),
                challenge.getRegistrationPhoneNumber(),
                challenge.getRegistrationPasswordHash(),
                role,
                challenge.getChannel() == OtpChallenge.Channel.EMAIL,
                challenge.getChannel() == OtpChallenge.Channel.SMS && challenge.getRegistrationPhoneNumber() != null
        );
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw accountConflict();
        }
    }

    private OtpChallenge dispatchAndSave(OtpChallenge challenge, String code) {
        enforceRequestLimit(challenge.getDestination(), challenge.getPurpose());
        if (challenge.getChannel() == OtpChallenge.Channel.EMAIL) {
            challenge = new OtpChallenge(
                    challenge.getPurpose(),
                    challenge.getChannel(),
                    challenge.getDestination(),
                    passwordEncoder.encode(code),
                    challenge.getExpiresAt(),
                    challenge.getUserId(),
                    challenge.getRegistrationName(),
                    challenge.getRegistrationEmail(),
                    challenge.getRegistrationPhoneNumber(),
                    challenge.getRegistrationPasswordHash(),
                    challenge.getRegistrationRole()
            );
            emailOtpDeliveryService.sendEmailCode(challenge.getDestination(), code);
        } else {
            smsOtpDeliveryService.startVerification(challenge.getDestination());
        }
        return otpChallengeRepository.save(challenge);
    }

    private void enforceRequestLimit(String destination, OtpChallenge.Purpose purpose) {
        Instant now = Instant.now();
        otpChallengeRepository.deleteByCreatedAtBefore(now.minus(RATE_LIMIT_WINDOW));
        otpChallengeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(destination, purpose)
                .filter(challenge -> challenge.getCreatedAt().isAfter(now.minus(RESEND_COOLDOWN)))
                .ifPresent(challenge -> {
                    throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_RATE_LIMITED", "Please wait before requesting another verification code.");
                });
        if (otpChallengeRepository.countByDestinationAndPurposeAndCreatedAtAfter(destination, purpose, now.minus(RATE_LIMIT_WINDOW)) >= MAX_REQUESTS_PER_HOUR) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_RATE_LIMITED", "Too many verification codes were requested. Please try again later.");
        }
    }

    private OtpChallenge.Channel parseChannel(String value) {
        try {
            return OtpChallenge.Channel.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw invalidRequest("Choose email or SMS verification.");
        }
    }

    private Role parseRole(String value) {
        Role role;
        try {
            role = Role.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw invalidRequest("Role must be HOST or ARTIST.");
        }
        if (role == Role.ADMIN) {
            throw invalidRequest("Public registration is limited to HOST and ARTIST accounts.");
        }
        return role;
    }

    private void validatePassword(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw invalidRequest("Password must be no more than 72 bytes.");
        }
    }

    private String normalizePhone(String phoneNumber) {
        String normalized = phoneNumber.trim();
        if (!E164_PHONE.matcher(normalized).matches()) {
            throw invalidRequest("Enter a valid phone number with country code, such as +14155552671.");
        }
        return normalized;
    }

    private String generateCode() {
        return "%06d".formatted(SECURE_RANDOM.nextInt(1_000_000));
    }

    private String maskDestination(String destination, OtpChallenge.Channel channel) {
        if (channel == OtpChallenge.Channel.SMS) {
            return "••••" + destination.substring(Math.max(0, destination.length() - 4));
        }
        int at = destination.indexOf('@');
        return destination.charAt(0) + "***" + destination.substring(at);
    }

    private AuthDtos.OtpChallengeResponse challengeResponse(OtpChallenge challenge) {
        return new AuthDtos.OtpChallengeResponse(
                challenge.getId().toString(),
                challenge.getChannel(),
                maskDestination(challenge.getDestination(), challenge.getChannel()),
                challenge.getPurpose()
        );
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
                "An account with this email or phone number already exists."
        );
    }

    private ApiException invalidRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", message);
    }
}
