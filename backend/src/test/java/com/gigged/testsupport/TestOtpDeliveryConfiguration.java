package com.gigged.testsupport;

import com.gigged.identity.auth.EmailOtpDeliveryService;
import com.gigged.identity.auth.SmsOtpDeliveryService;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.util.concurrent.atomic.AtomicReference;

@TestConfiguration
public class TestOtpDeliveryConfiguration {
    public static final AtomicReference<String> LAST_EMAIL_CODE = new AtomicReference<>();

    @Bean
    @Primary
    EmailOtpDeliveryService testEmailOtpDeliveryService() {
        return (address, code) -> LAST_EMAIL_CODE.set(code);
    }

    @Bean
    @Primary
    SmsOtpDeliveryService testSmsOtpDeliveryService() {
        return new SmsOtpDeliveryService() {
            @Override
            public void startVerification(String phoneNumber) {
            }

            @Override
            public boolean verifyCode(String phoneNumber, String code) {
                return "123456".equals(code);
            }
        };
    }
}
