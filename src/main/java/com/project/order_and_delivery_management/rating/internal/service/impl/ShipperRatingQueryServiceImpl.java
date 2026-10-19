package com.project.order_and_delivery_management.rating.internal.service.impl;

import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.rating.api.dto.response.ShipperReceivedRatingResponse;
import com.project.order_and_delivery_management.rating.api.service.ShipperRatingQueryService;
import com.project.order_and_delivery_management.rating.internal.entity.ShipperRating;
import com.project.order_and_delivery_management.rating.internal.mapper.ShipperRatingMapper;
import com.project.order_and_delivery_management.rating.internal.model.ShipperRatingQueryCriteria;
import com.project.order_and_delivery_management.rating.internal.repository.ShipperRatingRepository;
import com.project.order_and_delivery_management.user.api.dto.response.ShipperRatingStats;
import com.project.order_and_delivery_management.user.api.service.ShipperRatingStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipperRatingQueryServiceImpl
        implements ShipperRatingQueryService {

    private final ShipperRatingRepository shipperRatingRepository;
    private final ShipperRatingStatsService shipperRatingStatsService;
    private final ShipperRatingMapper shipperRatingMapper;

    @Override
    public ShipperRatingStats getStats(Long shipperId) {
        validateShipperId(shipperId);

        return shipperRatingStatsService.getRatingStats(
                shipperId
        );
    }

    @Override
    public PagedData<ShipperReceivedRatingResponse> getRatings(
            Long shipperId,
            int page,
            int size
    ) {
        ShipperRatingQueryCriteria criteria =
                ShipperRatingQueryCriteria.of(
                        shipperId,
                        page,
                        size
                );

        Page<ShipperRating> ratings =
                shipperRatingRepository.findByShipperId(
                        criteria.shipperId(),
                        criteria.pageRequest()
                );

        List<ShipperReceivedRatingResponse> content =
                ratings.getContent()
                        .stream()
                        .map(shipperRatingMapper::toShipperResponse)
                        .toList();

        return PagedData
                .<ShipperReceivedRatingResponse>builder()
                .page(ratings.getNumber())
                .size(ratings.getSize())
                .totalElements(ratings.getTotalElements())
                .totalPages(ratings.getTotalPages())
                .content(content)
                .build();
    }

    private void validateShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
    }
}