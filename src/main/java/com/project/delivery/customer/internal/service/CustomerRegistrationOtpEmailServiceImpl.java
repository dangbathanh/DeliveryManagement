package com.project.delivery.customer.internal.service;

import com.project.delivery.core.config.MailProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Locale;

import static com.project.delivery.core.constant.BaseConstant.REGISTER_OTP_TTL;

@Service
@RequiredArgsConstructor
public class CustomerRegistrationOtpEmailServiceImpl
        implements CustomerRegistrationOtpEmailService {

    private static final String OTP_SUBJECT_KEY =
            "mail.registration.otp.subject";
    private static final String OTP_BODY_KEY =
            "mail.registration.otp.body";

    private final JavaMailSender mailSender;
    private final MailProperties mailProperties;
    private final MessageSource messageSource;

    @Override
    public void sendRegistrationOtp(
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
                new Object[]{otp, REGISTER_OTP_TTL.toMinutes()},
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
