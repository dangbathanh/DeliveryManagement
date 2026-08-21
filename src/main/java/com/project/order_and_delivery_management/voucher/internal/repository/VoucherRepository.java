package com.project.order_and_delivery_management.voucher.internal.repository;

import com.project.order_and_delivery_management.core.constant.VoucherStatus;
import com.project.order_and_delivery_management.voucher.internal.entity.Voucher;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long>, AvailableVoucherQueryRepository {

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long voucherId);

    Page<Voucher> findByStatus(
            VoucherStatus status,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT voucher
    FROM Voucher voucher
    WHERE voucher.id = :voucherId
    """)
    Optional<Voucher> findByIdForUpdate(
            @Param("voucherId") Long voucherId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT voucher
        FROM Voucher voucher
        WHERE voucher.code = :code
        """)
    Optional<Voucher> findByCodeForUpdate(
            @Param("code") String code
    );

}