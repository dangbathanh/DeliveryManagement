package com.project.delivery.customer.internal.mapper;

import com.project.delivery.customer.api.dto.response.CustomerRegistrationOtpResponse;
import com.project.delivery.customer.internal.model.CustomerPendingRegistration;
import org.mapstruct.Mapper;

import java.time.Duration;
import java.time.Instant;

@Mapper(componentModel = "spring")
public interface CustomerRegistrationOtpMapper {

    default CustomerRegistrationOtpResponse toResponse(
            CustomerPendingRegistration pending
    ) {
        Instant now = Instant.now();

        return new CustomerRegistrationOtpResponse(
                pending.normalizedEmail(),
                secondsBetween(
                        now,
                        pending.verificationState().otpExpiredAt()
                ),
                secondsBetween(
                        now,
                        pending.verificationState().resendAvailableAt()
                ),
                secondsBetween(
                        now,
                        pending.verificationState().registrationExpiredAt()
                )
        );
    }

    private Integer secondsBetween(
            Instant now,
            Instant target
    ) {
        return Math.max(
                0,
                (int) Duration.between(now, target).toSeconds()
        );
    }
}
