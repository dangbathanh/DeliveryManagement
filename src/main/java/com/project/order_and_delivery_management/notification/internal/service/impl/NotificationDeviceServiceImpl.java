package com.project.order_and_delivery_management.notification.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.notification.api.dto.request.RegisterNotificationDeviceRequest;
import com.project.order_and_delivery_management.notification.api.dto.response.NotificationDeviceResponse;
import com.project.order_and_delivery_management.notification.api.service.NotificationDeviceService;
import com.project.order_and_delivery_management.notification.internal.entity.NotificationDevice;
import com.project.order_and_delivery_management.notification.internal.repository.NotificationDeviceRepository;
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
            AuthDomain authDomain,
            Long subjectId,
            RegisterNotificationDeviceRequest request
    ) {
        requireRecipient(authDomain, subjectId);

        String installationId =
                request.firebaseInstallationId().trim();

        Instant registeredAt = Instant.now();

        NotificationDevice device = deviceRepository
                .findByFirebaseInstallationId(installationId)
                .orElseGet(() -> NotificationDevice.create(
                        authDomain,
                        subjectId,
                        installationId,
                        request.platform(),
                        registeredAt
                ));

        if (device.getId() != null) {
            device.register(
                    authDomain,
                    subjectId,
                    installationId,
                    request.platform(),
                    registeredAt
            );
        }

        device = deviceRepository.saveAndFlush(device);

        log.info(
                "Notification device registered domain={} subjectId={} deviceId={} platform={}",
                authDomain,
                subjectId,
                device.getId(),
                device.getPlatform()
        );

        return toResponse(device);
    }

    @Override
    @Transactional
    public void deactivate(
            AuthDomain authDomain,
            Long subjectId,
            Long deviceId
    ) {
        requireRecipient(authDomain, subjectId);
        requireDeviceId(deviceId);

        NotificationDevice device = deviceRepository
                .findByIdAndAuthDomainAndSubjectId(
                        deviceId,
                        authDomain,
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
                    "Notification device deactivated domain={} subjectId={} deviceId={}",
                    authDomain,
                    subjectId,
                    deviceId
            );
        }
    }

    @Transactional(readOnly = true)
    public List<String> findActiveInstallationIds(
            AuthDomain authDomain,
            Long subjectId
    ) {
        requireRecipient(authDomain, subjectId);

        return deviceRepository
                .findAllByAuthDomainAndSubjectIdAndActiveTrue(
                        authDomain,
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
            AuthDomain authDomain,
            Long subjectId
    ) {
        if ((authDomain != AuthDomain.CUSTOMER
                && authDomain != AuthDomain.SHIPPER)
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