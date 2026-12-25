package com.project.delivery.customer.internal.entity;

import com.project.delivery.core.constant.AccountStatus;
import com.project.delivery.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customers")
@Getter
@NoArgsConstructor @AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(sql = "UPDATE customers SET is_deleted = true WHERE id = ?")
@SQLRestriction("is_deleted = false")
public class Customer extends BaseEntity {

    @Column(nullable = false, unique = true, length = 100)
    String username;

    @Column(name = "phone_number", nullable = false, unique = true, length = 20)
    String phoneNumber;

    @Column(unique = true)
    String email;

    @Column(nullable = false)
    String password;

    @Column(name = "date_of_birth")
    LocalDate dateOfBirth;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    List<CustomerAddress> addresses = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 50)
    @Builder.Default
    AccountStatus accountStatus = AccountStatus.ACTIVE;

    @Column(name = "restricted_at")
    Instant restrictedAt;

    @Column(name = "suspended_until")
    Instant suspendedUntil;

    @Column(name = "restricted_by_admin_id")
    Long restrictedByAdminId;

    @Column(name = "restriction_reason", length = 500)
    String restrictionReason;

    public boolean suspend(Instant until, String reason, Long adminId, Instant now) {
        if (accountStatus != AccountStatus.ACTIVE || until == null || !until.isAfter(now)) {
            return false;
        }

        accountStatus = AccountStatus.SUSPENDED;
        restrictedAt = now;
        suspendedUntil = until;
        restrictedByAdminId = adminId;
        restrictionReason = reason;
        return true;
    }

    public boolean ban(String reason, Long adminId, Instant now) {
        if (accountStatus != AccountStatus.ACTIVE && accountStatus != AccountStatus.SUSPENDED) {
            return false;
        }

        accountStatus = AccountStatus.BANNED;
        restrictedAt = now;
        suspendedUntil = null;
        restrictedByAdminId = adminId;
        restrictionReason = reason;
        return true;
    }

    public boolean restore() {
        if (accountStatus != AccountStatus.SUSPENDED && accountStatus != AccountStatus.BANNED) {
            return false;
        }

        clearRestriction();
        return true;
    }

    public boolean restoreExpiredSuspension(Instant now) {
        if (accountStatus != AccountStatus.SUSPENDED || suspendedUntil == null || suspendedUntil.isAfter(now)) {
            return false;
        }

        clearRestriction();
        return true;
    }

    private void clearRestriction() {
        accountStatus = AccountStatus.ACTIVE;
        restrictedAt = null;
        suspendedUntil = null;
        restrictedByAdminId = null;
        restrictionReason = null;
    }

    public void updateProfile(String username, LocalDate dateOfBirth) {
        this.username = username;
        this.dateOfBirth = dateOfBirth;
    }

    public void changePassword(String encodedPassword) {
        if (encodedPassword == null || encodedPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "Encoded customer password must not be blank"
            );
        }

        this.password = encodedPassword;
    }

}
