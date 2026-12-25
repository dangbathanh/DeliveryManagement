package com.project.delivery.shipper.internal.entity;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.core.entity.BaseEntity;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import java.time.Instant;

@Entity
@Table(name = "shippers")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(sql = "UPDATE shippers SET is_deleted = true WHERE id = ?")
@SQLRestriction("is_deleted = false")
public class Shipper extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_from_registration_id", unique = true)
    @Setter(AccessLevel.NONE)
    ShipperRegistration approvedFromRegistration;

    @Column(name = "phone_number", nullable = false, unique = true, length = 20)
    String phoneNumber;

    @Column(unique = true)
    String email;

    @Setter(AccessLevel.NONE)
    @Column(name = "keycloak_user_id", nullable = false, unique = true, updatable = false, length = 36)
    String keycloakUserId;

    @Setter(AccessLevel.NONE)
    @Column(name = "keycloak_sync_pending", nullable = false)
    @Builder.Default
    boolean keycloakSyncPending = true;

    @Column(name = "full_name")
    String fullName;

    @Column(name = "vehicle_type", length = 50)
    String vehicleType;

    @Column(name = "license_plate", unique = true, length = 50)
    String licensePlate;

    @Column(name = "driver_license_number", unique = true, length = 50)
    String driverLicenseNumber;

    @Column(name = "identity_image_front_url", length = 500)
    String identityImageFrontUrl;

    @Column(name = "identity_image_back_url", length = 500)
    String identityImageBackUrl;

    @Column(name = "driver_license_front_url", length = 500)
    String driverLicenseFrontUrl;

    @Column(name = "vehicle_registration_url", length = 500)
    String vehicleRegistrationUrl;

    @Enumerated(EnumType.STRING)
    @Setter(AccessLevel.NONE)
    @Column(name = "access_status", nullable = false, length = 30)
    @Builder.Default
    ShipperAccessStatus accessStatus = ShipperAccessStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Setter(AccessLevel.NONE)
    @Column(name = "onboarding_status", nullable = false, length = 30)
    @Builder.Default
    ShipperOnboardingStatus onboardingStatus =
            ShipperOnboardingStatus.PENDING_PROFILE;

    @Enumerated(EnumType.STRING)
    @Setter(AccessLevel.NONE)
    @Column(name = "online_status", nullable = false, length = 20)
    @Builder.Default
    ShipperOnlineStatus onlineStatus = ShipperOnlineStatus.OFFLINE;

    @Column(name = "cod_advance_limit", nullable = false)
    long codAdvanceLimit;

    @Column(name = "rating_score_total", nullable = false)
    @Builder.Default
    Long ratingScoreTotal = 0L;

    @Column(name = "rating_count", nullable = false)
    @Builder.Default
    Integer ratingCount = 0;

    @Column(name = "total_assigned_orders", nullable = false)
    @Builder.Default
    Integer totalAssignedOrders = 0;

    @Column(name = "total_accepted_orders", nullable = false)
    @Builder.Default
    Integer totalAcceptedOrders = 0;

    @Column(name = "total_completed_orders", nullable = false)
    @Builder.Default
    Integer totalCompletedOrders = 0;

    @Column(name = "total_cancelled_orders", nullable = false)
    @Builder.Default
    Integer totalCancelledOrders = 0;

    @Column(name = "restricted_at")
    Instant restrictedAt;

    @Column(name = "suspended_until")
    Instant suspendedUntil;

    @Column(name = "restricted_by_admin_id")
    Long restrictedByAdminId;

    @Column(name = "restriction_reason", length = 500)
    String restrictionReason;

    public boolean suspend(Instant until, String reason, Long adminId, Instant now) {
        if (accessStatus != ShipperAccessStatus.ACTIVE
                || onboardingStatus != ShipperOnboardingStatus.APPROVED
                || until == null
                || !until.isAfter(now)) {
            return false;
        }

        accessStatus = ShipperAccessStatus.SUSPENDED;
        onlineStatus = ShipperOnlineStatus.OFFLINE;
        restrictedAt = now;
        suspendedUntil = until;
        restrictedByAdminId = adminId;
        restrictionReason = reason;
        keycloakSyncPending = true;
        return true;
    }

    public boolean ban(String reason, Long adminId, Instant now) {
        if ((accessStatus != ShipperAccessStatus.ACTIVE
                && accessStatus != ShipperAccessStatus.SUSPENDED)
                || onboardingStatus != ShipperOnboardingStatus.APPROVED) {
            return false;
        }

        accessStatus = ShipperAccessStatus.BANNED;
        onlineStatus = ShipperOnlineStatus.OFFLINE;
        restrictedAt = now;
        suspendedUntil = null;
        restrictedByAdminId = adminId;
        restrictionReason = reason;
        keycloakSyncPending = true;
        return true;
    }

    public boolean restore() {
        if ((accessStatus != ShipperAccessStatus.SUSPENDED
                && accessStatus != ShipperAccessStatus.BANNED)
                || onboardingStatus != ShipperOnboardingStatus.APPROVED) {
            return false;
        }

        clearRestriction();
        return true;
    }

    public boolean restoreExpiredSuspension(Instant now) {
        if (accessStatus != ShipperAccessStatus.SUSPENDED
                || onboardingStatus != ShipperOnboardingStatus.APPROVED
                || suspendedUntil == null
                || suspendedUntil.isAfter(now)) {
            return false;
        }

        clearRestriction();
        return true;
    }

    public boolean isLoginAllowed() {
        return accessStatus == ShipperAccessStatus.ACTIVE;
    }

    public void completeKeycloakSync(boolean appliedLoginAllowed) {
        keycloakSyncPending = isLoginAllowed() != appliedLoginAllowed;
    }

    private void clearRestriction() {
        accessStatus = ShipperAccessStatus.ACTIVE;
        restrictedAt = null;
        suspendedUntil = null;
        restrictedByAdminId = null;
        restrictionReason = null;
        keycloakSyncPending = true;
    }

    public boolean submitOnboarding() {
        if (accessStatus != ShipperAccessStatus.ACTIVE
                || onboardingStatus != ShipperOnboardingStatus.PENDING_PROFILE) {
            return false;
        }

        onboardingStatus = ShipperOnboardingStatus.PENDING_APPROVAL;
        return true;
    }

    public boolean approveOnboarding(
            ShipperRegistration registration
    ) {
        if (accessStatus != ShipperAccessStatus.ACTIVE
                || onboardingStatus != ShipperOnboardingStatus.PENDING_APPROVAL) {
            return false;
        }

        if (registration == null) {
            return false;
        }

        if (registration.getStatus()
                != ShipperRegistrationStatus.APPROVED) {
            return false;
        }

        if (registration.getShipper() == null
                || getId() == null
                || !getId().equals(registration.getShipper().getId())) {
            return false;
        }

        fullName = registration.getFullName();
        vehicleType = registration.getVehicleType();
        licensePlate = registration.getLicensePlate();
        driverLicenseNumber = registration.getDriverLicenseNumber();
        identityImageFrontUrl =
                registration.getIdentityImageFrontUrl();
        identityImageBackUrl =
                registration.getIdentityImageBackUrl();
        driverLicenseFrontUrl =
                registration.getDriverLicenseFrontUrl();
        vehicleRegistrationUrl =
                registration.getVehicleRegistrationUrl();
        approvedFromRegistration = registration;
        onboardingStatus = ShipperOnboardingStatus.APPROVED;
        onlineStatus = ShipperOnlineStatus.OFFLINE;

        return true;
    }
    public boolean rejectOnboarding() {
        if (accessStatus != ShipperAccessStatus.ACTIVE
                || onboardingStatus != ShipperOnboardingStatus.PENDING_APPROVAL) {
            return false;
        }

        onboardingStatus = ShipperOnboardingStatus.PENDING_PROFILE;
        return true;
    }

    public boolean changeOnlineStatus(ShipperOnlineStatus targetStatus) {
        if (accessStatus != ShipperAccessStatus.ACTIVE
                || onboardingStatus != ShipperOnboardingStatus.APPROVED
                || targetStatus == null) {
            return false;
        }

        onlineStatus = targetStatus;
        return true;
    }

    public void recordRating(int score) {
        if (score < BaseConstant.SHIPPER_RATING_MIN_SCORE
                || score > BaseConstant.SHIPPER_RATING_MAX_SCORE) {
            throw new IllegalArgumentException(
                    "Rating score is outside the supported range"
            );
        }

        ratingScoreTotal = Math.addExact(
                ratingScoreTotal,
                (long) score
        );

        ratingCount = Math.addExact(ratingCount, 1);
    }
}
