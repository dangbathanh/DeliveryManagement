package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.core.constant.AccountStatus;
import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperAvailabilitySessionResponse;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperAvailabilitySummaryResponse;
import com.project.order_and_delivery_management.user.api.service.ShipperAvailabilityQueryService;
import com.project.order_and_delivery_management.user.internal.entity.Shipper;
import com.project.order_and_delivery_management.user.internal.entity.ShipperAvailabilitySession;
import com.project.order_and_delivery_management.user.internal.mapper.ShipperAvailabilitySessionMapper;
import com.project.order_and_delivery_management.user.internal.model.ShipperAvailabilityHistoryCriteria;
import com.project.order_and_delivery_management.user.internal.repository.ShipperAvailabilitySessionRepository;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipperAvailabilityQueryServiceImpl
        implements ShipperAvailabilityQueryService {

    private final ShipperRepository shipperRepository;
    private final ShipperAvailabilitySessionRepository sessionRepository;
    private final ShipperAvailabilitySessionMapper sessionMapper;

    @Override
    public PagedData<ShipperAvailabilitySessionResponse> getHistory(
            AuthDomain domain,
            Long shipperId,
            int page,
            int size
    ) {
        validateDomain(domain);
        requireActiveShipper(shipperId);

        ShipperAvailabilityHistoryCriteria criteria =
                ShipperAvailabilityHistoryCriteria.of(
                        shipperId,
                        page,
                        size
                );

        Page<ShipperAvailabilitySession> sessions =
                sessionRepository.findByShipperId(
                        criteria.shipperId(),
                        criteria.pageRequest()
                );

        List<ShipperAvailabilitySessionResponse> content =
                sessions.getContent()
                        .stream()
                        .map(sessionMapper::toResponse)
                        .toList();

        return PagedData
                .<ShipperAvailabilitySessionResponse>builder()
                .page(sessions.getNumber())
                .size(sessions.getSize())
                .totalElements(sessions.getTotalElements())
                .totalPages(sessions.getTotalPages())
                .content(content)
                .build();
    }

    @Override
    public ShipperAvailabilitySummaryResponse getSummary(
            AuthDomain domain,
            Long shipperId
    ) {
        validateDomain(domain);
        requireActiveShipper(shipperId);

        Long totalDurationMillis =
                sessionRepository.sumCompletedDurationMillis(
                        shipperId
                );

        if (totalDurationMillis == null
                || totalDurationMillis < 0) {
            throw new IllegalStateException(
                    "Shipper availability duration aggregate is invalid"
            );
        }

        return new ShipperAvailabilitySummaryResponse(
                totalDurationMillis / 1_000
        );
    }

    private void validateDomain(AuthDomain domain) {
        if (domain != AuthDomain.SHIPPER) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCESS_DENIED
            );
        }
    }

    private void requireActiveShipper(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }

        Shipper shipper = shipperRepository
                .findById(shipperId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.SHIPPER_NOT_FOUND
                ));

        if (shipper.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.SHIPPER_ONLINE_STATUS_NOT_ALLOWED,
                    shipper.getAccountStatus()
            );
        }
    }
}