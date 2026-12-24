package com.project.delivery.admin.internal.entity;

import com.project.delivery.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "admin_accounts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLDelete(sql = "UPDATE admin_accounts SET is_deleted = true WHERE id = ?")
@SQLRestriction("is_deleted = false")
public class AdminAccount extends BaseEntity {

    @Column(nullable = false, unique = true)
    String email;

    @Column(name = "full_name", nullable = false)
    String fullName;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    boolean isActive = true;
}
