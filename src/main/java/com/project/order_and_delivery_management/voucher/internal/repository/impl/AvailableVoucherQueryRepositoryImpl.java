package com.project.order_and_delivery_management.voucher.internal.repository.impl;

import com.project.order_and_delivery_management.core.constant.VoucherDiscountType;
import com.project.order_and_delivery_management.core.constant.VoucherStatus;
import com.project.order_and_delivery_management.voucher.internal.entity.Voucher;
import com.project.order_and_delivery_management.voucher.internal.entity.VoucherRedemption;
import com.project.order_and_delivery_management.voucher.internal.repository.AvailableVoucherQueryRepository;
import com.project.order_and_delivery_management.voucher.internal.repository.projection.AvailableVoucherProjection;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class AvailableVoucherQueryRepositoryImpl
        implements AvailableVoucherQueryRepository {

    private static final long SCORE_SCALE = 100L;

    private final EntityManager entityManager;

    @Override
    public Page<AvailableVoucherProjection> findAvailableForCustomer(
            Long customerId,
            long grossShippingFee,
            Instant now,
            Pageable pageable
    ) {
        CriteriaBuilder builder =
                entityManager.getCriteriaBuilder();

        List<AvailableVoucherProjection> content = findContent(
                builder,
                customerId,
                grossShippingFee,
                now,
                pageable
        );

        long totalElements = countAvailable(
                builder,
                customerId,
                grossShippingFee,
                now
        );

        return new PageImpl<>(
                content,
                pageable,
                totalElements
        );
    }

    private List<AvailableVoucherProjection> findContent(
            CriteriaBuilder builder,
            Long customerId,
            long grossShippingFee,
            Instant now,
            Pageable pageable
    ) {
        CriteriaQuery<AvailableVoucherProjection> query =
                builder.createQuery(
                        AvailableVoucherProjection.class
                );

        Root<Voucher> voucher = query.from(Voucher.class);

        Expression<Long> discountScore =
                buildDiscountScore(
                        builder,
                        voucher,
                        grossShippingFee
                );

        Predicate[] predicates = buildEligibilityPredicates(
                builder,
                query,
                voucher,
                customerId,
                grossShippingFee,
                now
        );

        query.select(
                builder.construct(
                        AvailableVoucherProjection.class,
                        voucher,
                        discountScore
                )
        );

        query.where(predicates);

        query.orderBy(
                builder.desc(discountScore),
                builder.asc(voucher.get("endsAt")),
                builder.asc(voucher.get("id"))
        );

        TypedQuery<AvailableVoucherProjection> typedQuery =
                entityManager.createQuery(query);

        typedQuery.setFirstResult(
                Math.toIntExact(pageable.getOffset())
        );
        typedQuery.setMaxResults(pageable.getPageSize());

        return typedQuery.getResultList();
    }

    private long countAvailable(
            CriteriaBuilder builder,
            Long customerId,
            long grossShippingFee,
            Instant now
    ) {
        CriteriaQuery<Long> query =
                builder.createQuery(Long.class);

        Root<Voucher> voucher = query.from(Voucher.class);

        Predicate[] predicates = buildEligibilityPredicates(
                builder,
                query,
                voucher,
                customerId,
                grossShippingFee,
                now
        );

        query.select(builder.count(voucher));
        query.where(predicates);

        return entityManager.createQuery(query)
                .getSingleResult();
    }

    private Predicate[] buildEligibilityPredicates(
            CriteriaBuilder builder,
            CriteriaQuery<?> query,
            Root<Voucher> voucher,
            Long customerId,
            long grossShippingFee,
            Instant now
    ) {
        Subquery<Long> customerUsage =
                buildCustomerUsageSubquery(
                        builder,
                        query,
                        voucher,
                        customerId
                );

        Predicate active = builder.equal(
                voucher.get("status"),
                VoucherStatus.ACTIVE
        );

        Predicate started = builder.lessThanOrEqualTo(
                voucher.<Instant>get("startsAt"),
                now
        );

        Predicate notExpired = builder.greaterThan(
                voucher.<Instant>get("endsAt"),
                now
        );

        Predicate hasGlobalQuota = builder.lessThan(
                voucher.<Long>get("redeemedCount"),
                voucher.<Long>get("totalUsageLimit")
        );

        Predicate meetsMinimumGrossFee = builder.lessThanOrEqualTo(
                voucher.<Long>get(
                        "minimumGrossShippingFee"
                ),
                grossShippingFee
        );

        Predicate hasCustomerQuota = builder.lessThan(
                customerUsage,
                voucher.<Integer>get(
                        "perCustomerUsageLimit"
                ).as(Long.class)
        );

        return new Predicate[]{
                active,
                started,
                notExpired,
                hasGlobalQuota,
                meetsMinimumGrossFee,
                hasCustomerQuota
        };
    }

    private Subquery<Long> buildCustomerUsageSubquery(
            CriteriaBuilder builder,
            CriteriaQuery<?> parentQuery,
            Root<Voucher> voucher,
            Long customerId
    ) {
        Subquery<Long> subquery =
                parentQuery.subquery(Long.class);

        Root<VoucherRedemption> redemption =
                subquery.from(VoucherRedemption.class);

        subquery.select(
                builder.count(redemption.get("id"))
        );

        subquery.where(
                builder.equal(
                        redemption.get("voucherId"),
                        voucher.get("id")
                ),
                builder.equal(
                        redemption.get("customerId"),
                        customerId
                ),
                builder.isNull(
                        redemption.get("releasedAt")
                )
        );

        return subquery;
    }

    private Expression<Long> buildDiscountScore(
            CriteriaBuilder builder,
            Root<Voucher> voucher,
            long grossShippingFee
    ) {
        Expression<Long> grossFee =
                builder.literal(grossShippingFee);

        Expression<Long> discountValue =
                voucher.get("discountValue");

        Expression<Long> maximumDiscount =
                voucher.get("maximumDiscountAmount");

        Expression<Long> fixedDiscountScore =
                buildFixedDiscountScore(
                        builder,
                        discountValue,
                        grossFee
                );

        Expression<Long> percentageDiscountScore =
                buildPercentageDiscountScore(
                        builder,
                        discountValue,
                        maximumDiscount,
                        grossFee
                );

        return builder.<Long>selectCase()
                .when(
                        builder.equal(
                                voucher.get("discountType"),
                                VoucherDiscountType.FIXED_AMOUNT
                        ),
                        fixedDiscountScore
                )
                .otherwise(percentageDiscountScore);
    }

    private Expression<Long> buildFixedDiscountScore(
            CriteriaBuilder builder,
            Expression<Long> discountValue,
            Expression<Long> grossFee
    ) {
        Expression<Long> configuredScore =
                builder.prod(
                        discountValue,
                        SCORE_SCALE
                );

        Expression<Long> grossFeeScore =
                builder.prod(
                        grossFee,
                        SCORE_SCALE
                );

        return builder.<Long>selectCase()
                .when(
                        builder.lessThan(
                                discountValue,
                                grossFee
                        ),
                        configuredScore
                )
                .otherwise(grossFeeScore);
    }

    private Expression<Long> buildPercentageDiscountScore(
            CriteriaBuilder builder,
            Expression<Long> discountValue,
            Expression<Long> maximumDiscount,
            Expression<Long> grossFee
    ) {
        Expression<Long> percentageProduct =
                builder.prod(
                        grossFee,
                        discountValue
                );

        Expression<Long> remainder = builder.function(
                "MOD",
                Long.class,
                percentageProduct,
                builder.literal(SCORE_SCALE)
        );

        Expression<Long> roundedScore =
                builder.diff(
                        percentageProduct,
                        remainder
                );

        Expression<Long> maximumScore =
                builder.prod(
                        maximumDiscount,
                        SCORE_SCALE
                );

        return builder.<Long>selectCase()
                .when(
                        builder.lessThan(
                                roundedScore,
                                maximumScore
                        ),
                        roundedScore
                )
                .otherwise(maximumScore);
    }
}