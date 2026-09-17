package com.project.order_and_delivery_management.notification.internal.entity;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.NotificationDevicePlatform;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Entity
@Table(name = "notification_devices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class NotificationDevice extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(
            name = "auth_domain",
            nullable = false,
            length = 30
    )
    AuthDomain authDomain;

    @Column(name = "subject_id", nullable = false)
    Long subjectId;

    @Column(
            name = "firebase_installation_id",
            nullable = false,
            unique = true,
            length = 255
    )
    String firebaseInstallationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    NotificationDevicePlatform platform;

    @Column(nullable = false)
    boolean active;

    @Column(
            name = "last_registered_at",
            nullable = false
    )
    Instant lastRegisteredAt;

    public static NotificationDevice create(
            AuthDomain authDomain,
            Long subjectId,
            String firebaseInstallationId,
            NotificationDevicePlatform platform,
            Instant registeredAt
    ) {
        NotificationDevice device =
                new NotificationDevice();

        device.register(
                authDomain,
                subjectId,
                firebaseInstallationId,
                platform,
                registeredAt
        );

        return device;
    }

    public void register(
            AuthDomain authDomain,
            Long subjectId,
            String firebaseInstallationId,
            NotificationDevicePlatform platform,
            Instant registeredAt
    ) {
        requireSupportedDomain(authDomain);
        requireSubjectId(subjectId);

        if (firebaseInstallationId == null
                || firebaseInstallationId.isBlank()
                || firebaseInstallationId.length() > 255) {
            throw new IllegalArgumentException(
                    "Firebase Installation ID is invalid"
            );
        }

        if (platform == null || registeredAt == null) {
            throw new IllegalArgumentException(
                    "Notification device metadata is required"
            );
        }

        this.authDomain = authDomain;
        this.subjectId = subjectId;
        this.firebaseInstallationId =
                firebaseInstallationId.trim();
        this.platform = platform;
        this.active = true;
        this.lastRegisteredAt = registeredAt;
    }

    public boolean deactivate() {
        if (!active) {
            return false;
        }

        active = false;
        return true;
    }

    private static void requireSupportedDomain(
            AuthDomain authDomain
    ) {
        if (authDomain != AuthDomain.CUSTOMER
                && authDomain != AuthDomain.SHIPPER) {
            throw new IllegalArgumentException(
                    "Notification device account domain is invalid"
            );
        }
    }

    private static void requireSubjectId(Long subjectId) {
        if (subjectId == null || subjectId <= 0) {
            throw new IllegalArgumentException(
                    "Notification device subject ID "
                            + "must be greater than zero"
            );
        }
    }
}