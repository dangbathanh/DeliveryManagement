package com.project.order_and_delivery_management.user.internal.entity;

import com.project.order_and_delivery_management.core.constant.ShipperRegistrationStatus;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "shipper_registrations")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(sql = "UPDATE shipper_registrations SET is_deleted = true WHERE id = ?")
@SQLRestriction("is_deleted = false")
public class ShipperRegistration extends BaseEntity {

    @Column(name = "full_name", nullable = false)
    String fullName;

    @Column(name = "vehicle_type", nullable = false, length = 50)
    String vehicleType;

    @Column(name = "license_plate", nullable = false, length = 50)
    String licensePlate;

    @Column(name = "driver_license_number", nullable = false, length = 50)
    String driverLicenseNumber;

    @Column(name = "identity_image_front_url", nullable = false, length = 500)
    String identityImageFrontUrl;

    @Column(name = "identity_image_back_url", nullable = false, length = 500)
    String identityImageBackUrl;

    @Column(name = "driver_license_front_url", nullable = false, length = 500)
    String driverLicenseFrontUrl;

    @Column(name = "vehicle_registration_url", nullable = false, length = 500)
    String vehicleRegistrationUrl;

    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    ShipperRegistrationStatus status = ShipperRegistrationStatus.PENDING;

    @Column(name = "rejection_reason", length = 500)
    String rejectionReason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shipper_id", nullable = false)
    Shipper shipper;

    public boolean approve() {
        if (status != ShipperRegistrationStatus.PENDING) {
            return false;
        }

        status = ShipperRegistrationStatus.APPROVED;
        rejectionReason = null;
        return true;
    }

    public boolean reject(String reason) {
        if (status != ShipperRegistrationStatus.PENDING) {
            return false;
        }

        status = ShipperRegistrationStatus.REJECTED;
        rejectionReason = reason.trim();
        return true;
    }


}