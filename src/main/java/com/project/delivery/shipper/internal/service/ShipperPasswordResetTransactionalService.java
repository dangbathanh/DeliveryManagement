package com.project.delivery.shipper.internal.service;

import com.project.delivery.core.util.Sha256TokenHasher;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.model.ShipperPasswordResetAuthorization;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ShipperPasswordResetTransactionalService {

    private final ShipperRepository shipperRepository;
    private final Sha256TokenHasher tokenHasher;

    @Transactional
    public boolean updatePasswordIfAuthorizationIsValid(
            ShipperPasswordResetAuthorization authorization,
            String encodedPassword
    ) {
        if (authorization.state()
                != ShipperPasswordResetAuthorization.State.PROCESSING) {
            throw new IllegalArgumentException(
                    "Processing shipper password reset authorization is required"
            );
        }

        Shipper shipper = shipperRepository.findByIdForUpdate(
                        authorization.shipperId()
                )
                .orElse(null);

        if (shipper == null
                || !Objects.equals(
                        shipper.getEmail(),
                        authorization.email()
                )) {
            return false;
        }

        String currentPasswordHashFingerprint = tokenHasher.hash(
                shipper.getPassword()
        );

        if (!Objects.equals(
                currentPasswordHashFingerprint,
                authorization.passwordHashFingerprint()
        )) {
            return false;
        }

        shipper.changePassword(encodedPassword);
        shipperRepository.saveAndFlush(shipper);
        return true;
    }
}
