package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.shipper.api.dto.response.ShipperRatingStats;
import com.project.delivery.shipper.api.service.ShipperRatingStatsService;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.mapper.ShipperRatingStatsMapper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class ShipperRatingStatsServiceImpl
        implements ShipperRatingStatsService {

    private final ShipperRepository shipperRepository;
    private final ShipperRatingStatsMapper shipperRatingStatsMapper;

    @Override
    public ShipperRatingStats recordRating(
            Long shipperId,
            int score
    ) {
        validateInput(shipperId, score);

        Shipper shipper = shipperRepository
                .findByIdForUpdate(shipperId)
                .orElseThrow(() -> new IllegalStateException(
                        "Rating references a missing Shipper"
                ));

        shipper.recordRating(score);
        shipperRepository.flush();

        return shipperRatingStatsMapper.toStats(shipper);
    }

    @Override
    public ShipperRatingStats getRatingStats(Long shipperId) {
        validateShipperId(shipperId);

        Shipper shipper = shipperRepository
                .findById(shipperId)
                .orElseThrow(() -> new IllegalStateException(
                        "Rating references a missing Shipper"
                ));

        return shipperRatingStatsMapper.toStats(shipper);
    }

    private void validateInput(Long shipperId, int score) {
        validateShipperId(shipperId);

        if (score < BaseConstant.SHIPPER_RATING_MIN_SCORE
                || score > BaseConstant.SHIPPER_RATING_MAX_SCORE) {
            throw new IllegalArgumentException(
                    "Rating score is outside the supported range"
            );
        }
    }

    private void validateShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
    }

}