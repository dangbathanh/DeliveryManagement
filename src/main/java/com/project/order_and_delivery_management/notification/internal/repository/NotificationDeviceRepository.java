package com.project.order_and_delivery_management.notification.internal.repository;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.notification.internal.entity.NotificationDevice;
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
    findByIdAndAuthDomainAndSubjectId(
            Long id,
            AuthDomain authDomain,
            Long subjectId
    );

    List<NotificationDevice>
    findAllByAuthDomainAndSubjectIdAndActiveTrue(
            AuthDomain authDomain,
            Long subjectId
    );

    List<NotificationDevice>
    findAllByFirebaseInstallationIdIn(
            Set<String> firebaseInstallationIds
    );
}