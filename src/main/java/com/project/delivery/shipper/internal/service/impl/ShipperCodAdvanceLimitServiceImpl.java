package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.dto.request.UpdateCodAdvanceLimitRequest;
import com.project.delivery.shipper.api.dto.response.CodAdvanceLimitResponse;
import com.project.delivery.shipper.api.service.ShipperCodAdvanceLimitService;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShipperCodAdvanceLimitServiceImpl implements ShipperCodAdvanceLimitService {

    private final ShipperRepository shipperRepository;

    @Override
    @Transactional(readOnly = true)
    public CodAdvanceLimitResponse getLimit(Long shipperId) {
        Shipper shipper = shipperRepository.findById(shipperId)
                .orElseThrow(this::shipperNotFound);

        return new CodAdvanceLimitResponse(shipper.getCodAdvanceLimit());
    }

    @Override
    @Transactional
    public CodAdvanceLimitResponse updateLimit(Long shipperId, UpdateCodAdvanceLimitRequest request) {
        Shipper shipper = shipperRepository.findByIdForUpdate(shipperId)
                .orElseThrow(this::shipperNotFound);

        shipper.setCodAdvanceLimit(request.amount());

        return new CodAdvanceLimitResponse(shipper.getCodAdvanceLimit());
    }

    private BusinessException shipperNotFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, ShipperErrorCode.SHIPPER_NOT_FOUND);
    }
}
