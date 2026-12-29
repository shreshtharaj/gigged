package com.gigged.identity.auth;

public interface EmailOtpDeliveryService {
    void sendEmailCode(String address, String code);
}
