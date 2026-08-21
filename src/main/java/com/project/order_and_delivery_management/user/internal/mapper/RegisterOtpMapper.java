package com.project.order_and_delivery_management.user.internal.mapper;


import com.project.order_and_delivery_management.user.api.dto.response.RegisterOtpResponse;
import com.project.order_and_delivery_management.user.internal.service.PendingRegisterData;
import org.mapstruct.Mapper;

import java.time.Duration;
import java.time.Instant;

@Mapper(componentModel = "spring")
public interface RegisterOtpMapper {

    default RegisterOtpResponse toResponse(PendingRegisterData data) {
        Instant now = Instant.now();

        return new RegisterOtpResponse(
                data.email(),
                secondsBetween(now, data.otpExpiredAt()),
                secondsBetween(now, data.resendAvailableAt()),
                secondsBetween(now, data.registrationExpiredAt())
        );
    }
    private Integer secondsBetween(Instant now, Instant target) {
        return Math.max(0, (int) Duration.between(now, target).toSeconds());
    }
}