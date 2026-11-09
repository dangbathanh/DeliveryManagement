package com.project.delivery.shipper.internal.mapper;

import com.project.delivery.shipper.api.dto.response.RegisterOtpResponse;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import org.mapstruct.Mapper;

import java.time.Duration;
import java.time.Instant;

@Mapper(componentModel = "spring")
public interface ShipperRegistrationOtpMapper {

    default RegisterOtpResponse toResponse(
            ShipperPendingRegistration pending
    ) {
        Instant now = Instant.now();

        return new RegisterOtpResponse(
                pending.normalizedEmail(),
                secondsBetween(
                        now,
                        pending.verificationState().otpExpiredAt()
                ),
                secondsBetween(
                        now,
                        pending.verificationState()
                                .resendAvailableAt()
                ),
                secondsBetween(
                        now,
                        pending.verificationState()
                                .registrationExpiredAt()
                )
        );
    }

    private Integer secondsBetween(
            Instant now,
            Instant target
    ) {
        return Math.max(
                0,
                (int) Duration.between(now, target)
                        .toSeconds()
        );
    }
}
