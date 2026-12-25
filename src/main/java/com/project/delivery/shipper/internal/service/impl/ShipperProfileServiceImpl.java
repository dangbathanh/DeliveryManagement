package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.dto.response.ShipperProfileResponse;
import com.project.delivery.shipper.api.service.ShipperProfileService;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.mapper.ShipperProfileMapper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShipperProfileServiceImpl implements ShipperProfileService {

    private final ShipperRepository shipperRepository;
    private final ShipperProfileMapper profileMapper;

    @Override
    @Transactional(readOnly = true)
    public ShipperProfileResponse getProfile(Long shipperId) {
        return shipperRepository.findById(shipperId)
                .map(profileMapper::toResponse)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ShipperErrorCode.SHIPPER_NOT_FOUND
                ));
    }
}
