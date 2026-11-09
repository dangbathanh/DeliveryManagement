package com.project.delivery.notification.internal.service.impl;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.notification.api.dto.request.RegisterNotificationDeviceRequest;
import com.project.delivery.notification.api.dto.response.NotificationDeviceResponse;
import com.project.delivery.notification.api.service.NotificationDeviceService;
import com.project.delivery.notification.internal.entity.NotificationDevice;
import com.project.delivery.notification.internal.repository.NotificationDeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDeviceServiceImpl
        implements NotificationDeviceService {

    private final NotificationDeviceRepository deviceRepository;

    @Override
    @Transactional
    public NotificationDeviceResponse register(
            AccountType accountType,
            Long subjectId,
            RegisterNotificationDeviceRequest request
    ) {
        requireRecipient(accountType, subjectId);

        String installationId =
                request.firebaseInstallationId().trim();

        Instant registeredAt = Instant.now();

        NotificationDevice device = deviceRepository
                .findByFirebaseInstallationId(installationId)
                .orElseGet(() -> NotificationDevice.create(
                        accountType,
                        subjectId,
                        installationId,
                        request.platform(),
                        registeredAt
                ));

        if (device.getId() != null) {
            device.register(
                    accountType,
                    subjectId,
                    installationId,
                    request.platform(),
                    registeredAt
            );
        }

        device = deviceRepository.saveAndFlush(device);

        log.info(
                "Notification device registered accountType={} subjectId={} deviceId={} platform={}",
                accountType,
                subjectId,
                device.getId(),
                device.getPlatform()
        );

        return toResponse(device);
    }

    @Override
    @Transactional
    public void deactivate(
            AccountType accountType,
            Long subjectId,
            Long deviceId
    ) {
        requireRecipient(accountType, subjectId);
        requireDeviceId(deviceId);

        NotificationDevice device = deviceRepository
                .findByIdAndAccountTypeAndSubjectId(
                        deviceId,
                        accountType,
                        subjectId
                )
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.NOTIFICATION_DEVICE_NOT_FOUND
                ));

        boolean changed = device.deactivate();

        if (changed) {
            deviceRepository.flush();

            log.info(
                    "Notification device deactivated accountType={} subjectId={} deviceId={}",
                    accountType,
                    subjectId,
                    deviceId
            );
        }
    }

    @Transactional(readOnly = true)
    public List<String> findActiveInstallationIds(
            AccountType accountType,
            Long subjectId
    ) {
        requireRecipient(accountType, subjectId);

        return deviceRepository
                .findAllByAccountTypeAndSubjectIdAndActiveTrue(
                        accountType,
                        subjectId
                )
                .stream()
                .map(NotificationDevice::getFirebaseInstallationId)
                .distinct()
                .toList();
    }

    @Transactional
    public int deactivateInvalidInstallations(
            Set<String> firebaseInstallationIds
    ) {
        if (firebaseInstallationIds == null
                || firebaseInstallationIds.isEmpty()) {
            return 0;
        }

        List<NotificationDevice> devices =
                deviceRepository
                        .findAllByFirebaseInstallationIdIn(
                                firebaseInstallationIds
                        );

        int deactivatedCount = 0;

        for (NotificationDevice device : devices) {
            if (device.deactivate()) {
                deactivatedCount++;
            }
        }

        if (deactivatedCount > 0) {
            deviceRepository.flush();

            log.info(
                    "Invalid Firebase installations deactivated count={}",
                    deactivatedCount
            );
        }

        return deactivatedCount;
    }

    private NotificationDeviceResponse toResponse(
            NotificationDevice device
    ) {
        return new NotificationDeviceResponse(
                device.getId(),
                device.getPlatform(),
                device.isActive(),
                device.getLastRegisteredAt()
        );
    }

    private void requireRecipient(
            AccountType accountType,
            Long subjectId
    ) {
        if ((accountType != AccountType.CUSTOMER
                && accountType != AccountType.SHIPPER)
                || subjectId == null
                || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Notification recipient is invalid"
            );
        }
    }

    private void requireDeviceId(Long deviceId) {
        if (deviceId == null || deviceId <= 0) {
            throw new IllegalArgumentException(
                    "Notification device ID "
                            + "must be greater than zero"
            );
        }
    }
}