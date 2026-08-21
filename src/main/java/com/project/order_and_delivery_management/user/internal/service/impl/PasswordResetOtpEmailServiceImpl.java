package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.user.api.service.PasswordResetOtpEmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PasswordResetOtpEmailServiceImpl
        implements PasswordResetOtpEmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    @Override
    public void sendPasswordResetOtp(
            String email,
            String otp
    ) {
        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(email);
        message.setSubject("OTP đặt lại mật khẩu");
        message.setText("""
                Mã OTP đặt lại mật khẩu của bạn là: %s

                Mã có hiệu lực trong 1 phút.
                Không chia sẻ mã này với bất kỳ ai.
                """.formatted(otp));

        mailSender.send(message);
    }
}
