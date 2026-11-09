package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.config.MailProperties;
import com.project.delivery.shipper.internal.service.ShipperPasswordResetOtpEmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Locale;

import static com.project.delivery.core.constant.BaseConstant.PASSWORD_RESET_OTP_TTL;

@Service
@RequiredArgsConstructor
public class ShipperPasswordResetOtpEmailServiceImpl
        implements ShipperPasswordResetOtpEmailService {

    private static final String OTP_SUBJECT_KEY =
            "mail.password-reset.otp.subject";
    private static final String OTP_BODY_KEY =
            "mail.password-reset.otp.body";

    private final JavaMailSender mailSender;
    private final MailProperties mailProperties;
    private final MessageSource messageSource;

    @Override
    public void sendPasswordResetOtp(
            String email,
            String otp,
            Locale locale
    ) {
        String subject = messageSource.getMessage(
                OTP_SUBJECT_KEY,
                null,
                locale
        );

        String body = messageSource.getMessage(
                OTP_BODY_KEY,
                new Object[]{
                        otp,
                        PASSWORD_RESET_OTP_TTL.toMinutes()
                },
                locale
        );

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailProperties.getFrom());
        message.setTo(email);
        message.setSubject(subject);
        message.setText(body);

        mailSender.send(message);
    }
}
