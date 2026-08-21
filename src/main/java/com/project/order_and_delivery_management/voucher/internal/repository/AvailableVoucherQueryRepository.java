package com.project.order_and_delivery_management.voucher.internal.repository;

import com.project.order_and_delivery_management.voucher.internal.repository.projection.AvailableVoucherProjection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface AvailableVoucherQueryRepository {

    Page<AvailableVoucherProjection> findAvailableForCustomer(
            Long customerId,
            long grossShippingFee,
            Instant now,
            Pageable pageable
    );
}