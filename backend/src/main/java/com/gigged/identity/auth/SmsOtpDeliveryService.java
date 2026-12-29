package com.gigged.identity.auth;

public interface SmsOtpDeliveryService {
    void startVerification(String phoneNumber);

    boolean verifyCode(String phoneNumber, String code);
}
