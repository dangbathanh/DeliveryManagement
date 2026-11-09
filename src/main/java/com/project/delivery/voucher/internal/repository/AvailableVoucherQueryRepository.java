package com.project.delivery.voucher.internal.repository;

import com.project.delivery.voucher.internal.repository.projection.AvailableVoucherProjection;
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