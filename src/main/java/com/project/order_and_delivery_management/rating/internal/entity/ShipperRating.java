package com.project.order_and_delivery_management.rating.internal.entity;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "shipper_ratings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@SQLRestriction("is_deleted = false")
public class ShipperRating extends BaseEntity {

    @Column(name = "order_id", nullable = false, updatable = false)
    Long orderId;

    @Column(name = "assignment_id", nullable = false, updatable = false)
    Long assignmentId;

    @Column(name = "shipper_id", nullable = false, updatable = false)
    Long shipperId;

    @Column(
            name = "rated_by_customer_id",
            nullable = false,
            updatable = false
    )
    Long ratedByCustomerId;

    @Column(nullable = false, updatable = false)
    Integer score;

    @Column(
            length = BaseConstant.SHIPPER_RATING_COMMENT_MAX_LENGTH,
            updatable = false
    )
    String comment;

    public static ShipperRating create(
            Long orderId,
            Long assignmentId,
            Long shipperId,
            Long ratedByCustomerId,
            int score,
            String comment
    ) {
        requireId(orderId, "Order ID");
        requireId(assignmentId, "Assignment ID");
        requireId(shipperId, "Shipper ID");
        requireId(ratedByCustomerId, "Customer ID");
        requireValidScore(score);

        ShipperRating rating = new ShipperRating();
        rating.orderId = orderId;
        rating.assignmentId = assignmentId;
        rating.shipperId = shipperId;
        rating.ratedByCustomerId = ratedByCustomerId;
        rating.score = score;
        rating.comment = normalizeComment(comment);
        return rating;
    }

    private static void requireId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero"
            );
        }
    }

    private static void requireValidScore(int score) {
        if (score < BaseConstant.SHIPPER_RATING_MIN_SCORE
                || score > BaseConstant.SHIPPER_RATING_MAX_SCORE) {
            throw new IllegalArgumentException(
                    "Rating score must be between "
                            + BaseConstant.SHIPPER_RATING_MIN_SCORE
                            + " and "
                            + BaseConstant.SHIPPER_RATING_MAX_SCORE
            );
        }
    }

    private static String normalizeComment(String comment) {
        if (comment == null || comment.isBlank()) {
            return null;
        }

        String normalized = comment.strip();

        if (normalized.length()
                > BaseConstant.SHIPPER_RATING_COMMENT_MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "Rating comment exceeds maximum length"
            );
        }

        return normalized;
    }
}