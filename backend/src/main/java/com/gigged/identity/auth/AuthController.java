package com.gigged.identity.auth;

import com.gigged.identity.model.UserAccount;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
// this is for defining endpoints
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.OtpChallengeResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(authService.register(request));
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/otp/login")
    public ResponseEntity<AuthDtos.OtpChallengeResponse> requestLoginOtp(@Valid @RequestBody AuthDtos.OtpRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(authService.requestLoginOtp(request));
    }

    @PostMapping("/otp/verify")
    public AuthDtos.AuthResponse verifyOtp(@Valid @RequestBody AuthDtos.OtpVerifyRequest request) {
        return authService.verifyOtp(request);
    }

    @GetMapping("/me")
    public AuthDtos.UserResponse currentUser(@AuthenticationPrincipal UserAccount user) {
        return new AuthDtos.UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getCreatedAt(), user.getProfileImageUrl());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String authorization) {
        authService.logout(authorization.substring("Bearer ".length()));
        return ResponseEntity.noContent().build();
    }
}