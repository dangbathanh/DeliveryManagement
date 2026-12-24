package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.internal.constant.ShipperRegistrationErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.model.CreatedShipperAccount;
import com.project.delivery.shipper.internal.model.ShipperPendingRegistration;
import com.project.delivery.shipper.internal.model.ShipperRegistrationData;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShipperRegistrationAccountTransactionalService {

    private final ShipperRepository shipperRepository;

    @Transactional
    public CreatedShipperAccount createAccount(
            ShipperPendingRegistration pending,
            String keycloakUserId
    ) {
        requireShipperRegistration(pending);

        ShipperRegistrationData registrationData = pending.registrationData();

        rejectIfShipperExists(
                pending.normalizedEmail(),
                registrationData.phoneNumber()
        );

        Shipper shipper = Shipper.builder()
                .email(pending.normalizedEmail())
                .phoneNumber(registrationData.phoneNumber())
                .keycloakUserId(keycloakUserId)
                .build();

        shipper = shipperRepository.saveAndFlush(shipper);

        return new CreatedShipperAccount(
                shipper.getId(),
                shipper.getAccessStatus()
        );
    }

    public void rejectIfShipperExists(
            String email,
            String phoneNumber
    ) {
        if (shipperRepository.existsByEmail(email)) {
            throw new BusinessException(
                    ShipperRegistrationErrorCode.SHIPPER_EMAIL_EXISTS
            );
        }

        if (shipperRepository.existsByPhoneNumber(phoneNumber)) {
            throw new BusinessException(
                    ShipperRegistrationErrorCode.SHIPPER_PHONE_EXISTS
            );
        }
    }

    public boolean existsByKeycloakUserId(String keycloakUserId) {
        return shipperRepository.existsByKeycloakUserId(keycloakUserId);
    }

    private void requireShipperRegistration(
            ShipperPendingRegistration pending
    ) {
        if (pending.accountType() != AccountType.SHIPPER) {
            throw new IllegalArgumentException(
                    "Shipper registration account type is required"
            );
        }
    }
}
