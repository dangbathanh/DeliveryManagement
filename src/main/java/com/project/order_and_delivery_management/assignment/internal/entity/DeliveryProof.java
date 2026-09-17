package com.project.order_and_delivery_management.assignment.internal.entity;

import com.project.order_and_delivery_management.core.constant.DeliveryProofType;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Entity
@Table(name = "delivery_proofs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class DeliveryProof extends BaseEntity {

    @Column(name = "order_id", nullable = false)
    Long orderId;

    @Column(name = "assignment_id", nullable = false)
    Long assignmentId;

    @Column(name = "shipper_id", nullable = false)
    Long shipperId;

    @Enumerated(EnumType.STRING)
    @Column(name = "proof_type", nullable = false, length = 30)
    DeliveryProofType proofType;

    @Column(nullable = false)
    int sequence;

    @Column(name = "object_key", nullable = false, length = 500)
    String objectKey;

    @Column(name = "content_type", nullable = false, length = 50)
    String contentType;

    @Column(name = "size_bytes", nullable = false)
    long sizeBytes;

    @Column(name = "recorded_at", nullable = false)
    Instant recordedAt;

    public static DeliveryProof create(
            Long orderId,
            Long assignmentId,
            Long shipperId,
            DeliveryProofType proofType,
            int sequence,
            String objectKey,
            String contentType,
            long sizeBytes,
            Instant recordedAt
    ) {
        if (orderId == null || orderId <= 0
                || assignmentId == null || assignmentId <= 0
                || shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Delivery proof IDs must be greater than zero"
            );
        }

        if (proofType == null || recordedAt == null) {
            throw new IllegalArgumentException(
                    "Delivery proof type and time are required"
            );
        }

        if (sequence < 0
                || objectKey == null || objectKey.isBlank()
                || contentType == null || contentType.isBlank()
                || sizeBytes <= 0) {
            throw new IllegalArgumentException(
                    "Delivery proof metadata is invalid"
            );
        }

        DeliveryProof proof = new DeliveryProof();
        proof.orderId = orderId;
        proof.assignmentId = assignmentId;
        proof.shipperId = shipperId;
        proof.proofType = proofType;
        proof.sequence = sequence;
        proof.objectKey = objectKey;
        proof.contentType = contentType;
        proof.sizeBytes = sizeBytes;
        proof.recordedAt = recordedAt;
        return proof;
    }
}