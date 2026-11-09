package com.project.delivery.notification.internal.repository;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.notification.internal.entity.NotificationDevice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface NotificationDeviceRepository
        extends JpaRepository<NotificationDevice, Long> {

    Optional<NotificationDevice>
    findByFirebaseInstallationId(
            String firebaseInstallationId
    );

    Optional<NotificationDevice>
    findByIdAndAccountTypeAndSubjectId(
            Long id,
            AccountType accountType,
            Long subjectId
    );

    List<NotificationDevice>
    findAllByAccountTypeAndSubjectIdAndActiveTrue(
            AccountType accountType,
            Long subjectId
    );

    List<NotificationDevice>
    findAllByFirebaseInstallationIdIn(
            Set<String> firebaseInstallationIds
    );
}