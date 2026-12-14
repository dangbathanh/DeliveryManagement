package com.project.delivery.voucher.internal.service.impl;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.VoucherRedemptionReleaseReason;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.voucher.api.dto.request.RedeemVoucherRequest;
import com.project.delivery.voucher.api.dto.response.VoucherDiscountEstimate;
import com.project.delivery.voucher.api.dto.response.VoucherRedemptionResult;
import com.project.delivery.voucher.api.service.VoucherRedemptionService;
import com.project.delivery.voucher.internal.entity.Voucher;
import com.project.delivery.voucher.internal.entity.VoucherRedemption;
import com.project.delivery.voucher.internal.mapper.VoucherMapper;
import com.project.delivery.voucher.internal.repository.VoucherRedemptionRepository;
import com.project.delivery.voucher.internal.repository.VoucherRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherRedemptionServiceImpl
        implements VoucherRedemptionService {

    private final VoucherRepository voucherRepository;
    private final VoucherRedemptionRepository redemptionRepository;
    private final VoucherMapper voucherMapper;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public VoucherRedemptionResult redeem(
            RedeemVoucherRequest request
    ) {
        validateRequest(request);

        Voucher voucher = getVoucherForUpdate(
                request.voucherCode()
        );

        Instant now = Instant.now();

        validateOrderNotRedeemed(request.orderId());

        validateVoucherEligibility(
                voucher,
                request.grossShippingFee(),
                now
        );

        validateCustomerQuota(
                voucher,
                request.customerId()
        );

        long discountAmount = voucher.recordRedemption(
                now,
                request.grossShippingFee()
        );

        VoucherRedemption redemption = createRedemption(
                voucher,
                request,
                discountAmount,
                now
        );

        redemptionRepository.saveAndFlush(redemption);

        log.info(
                "Voucher redeemed voucherId={} code={} customerId={} orderId={} grossShippingFee={} discountAmount={} payableShippingFee={}",
                voucher.getId(),
                voucher.getCode(),
                request.customerId(),
                request.orderId(),
                request.grossShippingFee(),
                discountAmount,
                redemption.getPayableShippingFee()
        );

        return voucherMapper.toRedemptionResult(
                voucher,
                request.grossShippingFee(),
                discountAmount
        );
    }

    @Override
    @Transactional(readOnly = true)
    public VoucherDiscountEstimate estimateDiscount(
            Long customerId,
            String voucherCode,
            long grossShippingFee
    ) {
        validateVoucherInput(
                voucherCode,
                grossShippingFee
        );

        Voucher voucher = voucherRepository
                .findByCode(normalizeCode(voucherCode))
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.VOUCHER_NOT_FOUND
                ));

        validateVoucherEligibility(
                voucher,
                grossShippingFee,
                Instant.now()
        );

        validateCustomerQuota(
                voucher,
                customerId
        );

        long discountAmount = voucher.calculateDiscount(
                grossShippingFee
        );

        return new VoucherDiscountEstimate(
                voucher.getCode(),
                discountAmount,
                grossShippingFee - discountAmount
        );
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseByOrderId(
            Long orderId,
            Long customerId
    ) {
        if (orderId == null
                || orderId <= 0
                || customerId == null
                || customerId <= 0) {
            throw new IllegalArgumentException(
                    "Order and Customer IDs must be greater than zero"
            );
        }

        VoucherRedemption redemption = redemptionRepository
                .findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalStateException(
                        "Voucher redemption is missing for Order " + orderId
                ));

        if (!redemption.getCustomerId().equals(customerId)) {
            throw new IllegalStateException(
                    "Voucher redemption Customer does not match Order owner"
            );
        }

        if (redemption.getReleasedAt() != null) {
            return;
        }

        Voucher voucher = voucherRepository
                .findByIdForUpdate(redemption.getVoucherId())
                .orElseThrow(() -> new IllegalStateException(
                        "Voucher is missing for redemption "
                                + redemption.getId()
                ));

        boolean released = redemption.release(
                VoucherRedemptionReleaseReason.ORDER_CANCELLED,
                Instant.now()
        );

        if (released) {
            voucher.releaseRedemption();
            redemptionRepository.flush();
        }
    }

    private Voucher getVoucherForUpdate(
            String voucherCode
    ) {
        return voucherRepository
                .findByCodeForUpdate(normalizeCode(voucherCode))
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.VOUCHER_NOT_FOUND
                ));
    }

    private String normalizeCode(String voucherCode) {
        return voucherCode
                .trim()
                .toUpperCase(Locale.ROOT);
    }

    private void validateOrderNotRedeemed(Long orderId) {
        if (redemptionRepository.existsByOrderId(orderId)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_ORDER_ALREADY_REDEEMED
            );
        }
    }

    private void validateVoucherEligibility(
            Voucher voucher,
            long grossShippingFee,
            Instant now
    ) {
        if (!voucher.isAvailableAt(now)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_NOT_AVAILABLE
            );
        }

        if (grossShippingFee
                < voucher.getMinimumGrossShippingFee()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_MINIMUM_GROSS_FEE_NOT_MET,
                    voucher.getMinimumGrossShippingFee()
            );
        }

        if (!voucher.hasGlobalQuota()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_TOTAL_USAGE_LIMIT_REACHED
            );
        }
    }

    private void validateCustomerQuota(
            Voucher voucher,
            Long customerId
    ) {
        long customerUsage = redemptionRepository
                .countActiveRedemptions(
                        voucher.getId(),
                        customerId
                );

        if (customerUsage
                >= voucher.getPerCustomerUsageLimit()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_CUSTOMER_USAGE_LIMIT_REACHED
            );
        }
    }

    private VoucherRedemption createRedemption(
            Voucher voucher,
            RedeemVoucherRequest request,
            long discountAmount,
            Instant now
    ) {
        return VoucherRedemption.create(
                voucher,
                request.customerId(),
                request.orderId(),
                request.grossShippingFee(),
                discountAmount,
                now
        );
    }

    private void validateRequest(
            RedeemVoucherRequest request
    ) {
        if (request == null
                || request.orderId() == null
                || request.orderId() <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        validateVoucherInput(
                request.voucherCode(),
                request.grossShippingFee()
        );
    }

    private void validateVoucherInput(
            String voucherCode,
            long grossShippingFee
    ) {
        if (voucherCode == null
                || voucherCode.isBlank()
                || grossShippingFee < 0
                || grossShippingFee
                > BaseConstant.SHIPPING_MAX_AMOUNT_VND) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

}