package com.gigged.identity.auth;

import com.gigged.common.error.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class SmtpOtpDeliveryService implements EmailOtpDeliveryService {
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String fromAddress;

    public SmtpOtpDeliveryService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${gigged.otp.email.from:}") String fromAddress
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.fromAddress = fromAddress;
    }

    @Override
    public void sendEmailCode(String address, String code) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (fromAddress.isBlank() || mailSender == null) {
            throw deliveryNotConfigured();
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(address);
        message.setSubject("Your Gigged verification code");
        message.setText("Your Gigged verification code is " + code + ". It expires in 5 minutes. If you did not request it, you can ignore this email.");
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "OTP_DELIVERY_FAILED", "We could not send your verification code. Please try again later.");
        }
    }

    private ApiException deliveryNotConfigured() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "OTP_DELIVERY_NOT_CONFIGURED", "Email verification is not configured. Please contact support.");
    }
}
