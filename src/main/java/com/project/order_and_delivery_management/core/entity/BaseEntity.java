package com.project.order_and_delivery_management.core.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.Date;

@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    Long id;

    @Basic
    @CreatedDate
    @Column(name = "created_at", updatable = false)
    Instant createdAt;

    @Basic
    @CreatedBy
    @Column(name = "created_by", updatable = false)
    String createdBy;

    @Basic
    @LastModifiedDate
    @Column(name = "updated_at")
    Instant updatedAt;

    @Basic
    @LastModifiedBy
    @Column(name = "updated_by")
    String updatedBy;

    @Column(name = "is_deleted")
    Boolean isDeleted = false;

    @PrePersist
    public void prePersist() {
        this.updatedAt = null;
        this.updatedBy = null;
    }
}
