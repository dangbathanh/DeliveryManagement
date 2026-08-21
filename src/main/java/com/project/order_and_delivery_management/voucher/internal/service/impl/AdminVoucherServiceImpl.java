package com.project.order_and_delivery_management.voucher.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.VoucherStatus;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.voucher.api.dto.request.UpsertVoucherRequest;
import com.project.order_and_delivery_management.voucher.api.dto.response.VoucherResponse;
import com.project.order_and_delivery_management.voucher.api.service.AdminVoucherService;
import com.project.order_and_delivery_management.voucher.internal.entity.Voucher;
import com.project.order_and_delivery_management.voucher.internal.mapper.VoucherMapper;
import com.project.order_and_delivery_management.voucher.internal.repository.VoucherRepository;
import com.project.order_and_delivery_management.voucher.internal.service.VoucherConfigurationValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminVoucherServiceImpl
        implements AdminVoucherService {

    private final VoucherRepository voucherRepository;
    private final VoucherMapper voucherMapper;
    private final VoucherConfigurationValidator validator;

    @Override
    @Transactional(readOnly = true)
    public PagedData<VoucherResponse> getVouchers(
            VoucherStatus status,
            int page,
            int size
    ) {
        validatePagination(page, size);

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<Voucher> vouchers = status == null
                ? voucherRepository.findAll(pageRequest)
                : voucherRepository.findByStatus(
                status,
                pageRequest
        );

        return PagedData.<VoucherResponse>builder()
                .page(vouchers.getNumber())
                .size(vouchers.getSize())
                .totalElements(vouchers.getTotalElements())
                .totalPages(vouchers.getTotalPages())
                .content(
                        voucherMapper.toResponses(
                                vouchers.getContent()
                        )
                )
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public VoucherResponse getVoucher(Long voucherId) {
        validateVoucherId(voucherId);

        Voucher voucher = voucherRepository.findById(voucherId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.VOUCHER_NOT_FOUND
                ));

        return voucherMapper.toResponse(voucher);
    }

    @Override
    @Transactional
    public VoucherResponse createVoucher(
            Long adminId,
            UpsertVoucherRequest request
    ) {
        validateAdminId(adminId);
        validateConfiguration(request);

        if (request.lockVersion() != null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        String normalizedCode =
                normalizeCode(request.code());

        if (voucherRepository.existsByCode(normalizedCode)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_CODE_EXISTS
            );
        }

        Voucher voucher = Voucher.createDraft(
                normalizedCode,
                request.name(),
                request.description(),
                request.discountType(),
                request.discountValue(),
                request.maximumDiscountAmount(),
                request.minimumGrossShippingFee(),
                request.totalUsageLimit(),
                request.perCustomerUsageLimit(),
                request.startsAt(),
                request.endsAt()
        );

        try {
            voucher = voucherRepository.saveAndFlush(voucher);
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_CODE_EXISTS
            );
        }

        log.info(
                "Voucher created voucherId={} code={} adminId={}",
                voucher.getId(),
                voucher.getCode(),
                adminId
        );

        return voucherMapper.toResponse(voucher);
    }

    @Override
    @Transactional
    public VoucherResponse updateVoucher(
            Long voucherId,
            Long adminId,
            UpsertVoucherRequest request
    ) {
        validateVoucherId(voucherId);
        validateAdminId(adminId);
        validateConfiguration(request);

        Voucher voucher = voucherRepository.findById(voucherId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.VOUCHER_NOT_FOUND
                ));

        if (voucher.getStatus() != VoucherStatus.DRAFT) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_NOT_EDITABLE,
                    voucher.getStatus()
            );
        }

        if (request.lockVersion() == null
                || !request.lockVersion().equals(
                voucher.getLockVersion()
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_VERSION_CONFLICT
            );
        }

        String normalizedCode =
                normalizeCode(request.code());

        if (voucherRepository.existsByCodeAndIdNot(
                normalizedCode,
                voucherId
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_CODE_EXISTS
            );
        }

        voucher.updateDraft(
                normalizedCode,
                request.name(),
                request.description(),
                request.discountType(),
                request.discountValue(),
                request.maximumDiscountAmount(),
                request.minimumGrossShippingFee(),
                request.totalUsageLimit(),
                request.perCustomerUsageLimit(),
                request.startsAt(),
                request.endsAt()
        );

        try {
            voucherRepository.flush();
        } catch (
                ObjectOptimisticLockingFailureException exception
        ) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_VERSION_CONFLICT
            );
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_CODE_EXISTS
            );
        }

        log.info(
                "Voucher updated voucherId={} code={} adminId={}",
                voucher.getId(),
                voucher.getCode(),
                adminId
        );

        return voucherMapper.toResponse(voucher);
    }

    @Override
    @Transactional
    public VoucherResponse activateVoucher(
            Long voucherId,
            Long adminId
    ) {
        validateVoucherId(voucherId);
        validateAdminId(adminId);

        Voucher voucher = voucherRepository
                .findByIdForUpdate(voucherId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.VOUCHER_NOT_FOUND
                ));

        if (voucher.getStatus() != VoucherStatus.DRAFT) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_STATUS_INVALID,
                    voucher.getStatus()
            );
        }

        Instant now = Instant.now();

        if (!validator.isValidForActivation(voucher, now)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_CONFIGURATION_INVALID
            );
        }

        voucher.activate(now);
        voucherRepository.flush();

        log.info(
                "Voucher activated voucherId={} code={} adminId={}",
                voucher.getId(),
                voucher.getCode(),
                adminId
        );

        return voucherMapper.toResponse(voucher);
    }

    @Override
    @Transactional
    public VoucherResponse disableVoucher(
            Long voucherId,
            Long adminId
    ) {
        validateVoucherId(voucherId);
        validateAdminId(adminId);

        Voucher voucher = voucherRepository
                .findByIdForUpdate(voucherId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.VOUCHER_NOT_FOUND
                ));

        if (voucher.getStatus() != VoucherStatus.ACTIVE) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.VOUCHER_STATUS_INVALID,
                    voucher.getStatus()
            );
        }

        Instant now = Instant.now();
        voucher.disable(now);
        voucherRepository.flush();

        log.info(
                "Voucher disabled voucherId={} code={} adminId={}",
                voucher.getId(),
                voucher.getCode(),
                adminId
        );

        return voucherMapper.toResponse(voucher);
    }

    private void validateConfiguration(
            UpsertVoucherRequest request
    ) {
        if (!validator.isValid(request)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VOUCHER_CONFIGURATION_INVALID
            );
        }
    }

    private void validatePagination(int page, int size) {
        if (page < 0
                || size < 1
                || size > BaseConstant.VOUCHER_MAX_PAGE_SIZE) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void validateVoucherId(Long voucherId) {
        if (voucherId == null || voucherId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void validateAdminId(Long adminId) {
        if (adminId == null || adminId <= 0) {
            throw new IllegalArgumentException(
                    "Admin ID must be greater than zero"
            );
        }
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

}