package com.gigged.identity.auth;

import com.gigged.common.error.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidOtpException extends ApiException {
    public InvalidOtpException() {
        super(HttpStatus.UNAUTHORIZED, "INVALID_OTP", "That verification code is invalid or expired. Request a new code and try again.");
    }
}
