package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.config.MailProperties;
import com.project.delivery.shipper.internal.service.impl.ShipperRegistrationOtpEmailServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Locale;

import static com.project.delivery.core.constant.BaseConstant.REGISTER_OTP_TTL;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShipperRegistrationOtpEmailServiceImplTest {

    private static final String EMAIL =
            "shipper@example.com";
    private static final String OTP =
            "123456";
    private static final String FROM_EMAIL =
            "no-reply@example.com";
    private static final String SUBJECT =
            "Shipper registration OTP";
    private static final String BODY =
            "Your OTP is 123456";
    private static final Locale LOCALE =
            Locale.ENGLISH;

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private MailProperties mailProperties;

    @Mock
    private MessageSource messageSource;

    @InjectMocks
    private ShipperRegistrationOtpEmailServiceImpl service;

    @Test
    void sendRegistrationOtp_whenInputIsValid_sendsLocalizedEmail() {
        // Arrange
        when(mailProperties.getFrom())
                .thenReturn(FROM_EMAIL);

        when(messageSource.getMessage(
                eq("mail.registration.otp.subject"),
                isNull(),
                eq(LOCALE)
        )).thenReturn(SUBJECT);

        when(messageSource.getMessage(
                eq("mail.registration.otp.body"),
                any(Object[].class),
                eq(LOCALE)
        )).thenReturn(BODY);

        ArgumentCaptor<Object[]> bodyArgumentsCaptor =
                ArgumentCaptor.forClass(Object[].class);

        ArgumentCaptor<SimpleMailMessage> messageCaptor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        // Act
        service.sendRegistrationOtp(
                EMAIL,
                OTP,
                LOCALE
        );

        // Assert
        verify(messageSource).getMessage(
                eq("mail.registration.otp.body"),
                bodyArgumentsCaptor.capture(),
                eq(LOCALE)
        );

        assertArrayEquals(
                new Object[]{
                        OTP,
                        REGISTER_OTP_TTL.toMinutes()
                },
                bodyArgumentsCaptor.getValue()
        );

        verify(mailSender).send(messageCaptor.capture());

        SimpleMailMessage sentMessage =
                messageCaptor.getValue();

        assertAll(
                () -> assertEquals(
                        FROM_EMAIL,
                        sentMessage.getFrom()
                ),
                () -> assertArrayEquals(
                        new String[]{EMAIL},
                        sentMessage.getTo()
                ),
                () -> assertEquals(
                        SUBJECT,
                        sentMessage.getSubject()
                ),
                () -> assertEquals(
                        BODY,
                        sentMessage.getText()
                )
        );
    }

    @Test
    void sendRegistrationOtp_whenMailSenderFails_propagatesException() {
        // Arrange
        when(mailProperties.getFrom())
                .thenReturn(FROM_EMAIL);

        when(messageSource.getMessage(
                eq("mail.registration.otp.subject"),
                isNull(),
                eq(LOCALE)
        )).thenReturn(SUBJECT);

        when(messageSource.getMessage(
                eq("mail.registration.otp.body"),
                any(Object[].class),
                eq(LOCALE)
        )).thenReturn(BODY);

        MailSendException expectedException =
                new MailSendException("Mail server unavailable");

        doThrow(expectedException)
                .when(mailSender)
                .send(any(SimpleMailMessage.class));

        // Act
        MailSendException actualException = assertThrows(
                MailSendException.class,
                () -> service.sendRegistrationOtp(
                        EMAIL,
                        OTP,
                        LOCALE
                )
        );

        // Assert
        assertSame(
                expectedException,
                actualException
        );
    }
}



