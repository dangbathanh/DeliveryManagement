package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.shipper.api.dto.response.ShipperAvailabilitySessionResponse;
import com.project.delivery.shipper.api.dto.response.ShipperAvailabilitySummaryResponse;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.service.ShipperAvailabilityQueryService;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.entity.ShipperAvailabilitySession;
import com.project.delivery.shipper.internal.mapper.ShipperAvailabilitySessionMapper;
import com.project.delivery.shipper.internal.model.ShipperAvailabilityHistoryCriteria;
import com.project.delivery.shipper.internal.repository.ShipperAvailabilitySessionRepository;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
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
            Long shipperId,
            int page,
            int size
    ) {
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
    public ShipperAvailabilitySummaryResponse getSummary(Long shipperId) {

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
                        ShipperErrorCode.SHIPPER_NOT_FOUND
                ));

        if (shipper.getAccessStatus() != ShipperAccessStatus.ACTIVE
                || shipper.getOnboardingStatus()
                != ShipperOnboardingStatus.APPROVED) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ShipperErrorCode.ONLINE_STATUS_NOT_ALLOWED,
                    shipper.getAccessStatus(),
                    shipper.getOnboardingStatus()
            );
        }
    }
}
