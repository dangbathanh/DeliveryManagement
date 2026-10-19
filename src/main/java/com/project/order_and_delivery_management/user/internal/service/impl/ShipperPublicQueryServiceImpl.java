package com.project.order_and_delivery_management.user.internal.service.impl;

import com.project.order_and_delivery_management.user.api.dto.response.ShipperPublicSummary;
import com.project.order_and_delivery_management.user.api.service.ShipperPublicQueryService;
import com.project.order_and_delivery_management.user.internal.mapper.ShipperPublicSummaryMapper;
import com.project.order_and_delivery_management.user.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipperPublicQueryServiceImpl
        implements ShipperPublicQueryService {

    private final ShipperRepository shipperRepository;
    private final ShipperPublicSummaryMapper shipperPublicSummaryMapper;

    @Override
    public Map<Long, ShipperPublicSummary> getPublicSummaries(
            Set<Long> shipperIds
    ) {
        validateShipperIds(shipperIds);

        if (shipperIds.isEmpty()) {
            return Map.of();
        }

        return shipperRepository
                .findPublicSummariesByIdIn(shipperIds)
                .stream()
                .map(shipperPublicSummaryMapper::toSummary)
                .collect(Collectors.toUnmodifiableMap(
                        ShipperPublicSummary::shipperId,
                        Function.identity()
                ));
    }

    private void validateShipperIds(Set<Long> shipperIds) {
        if (shipperIds == null) {
            throw new IllegalArgumentException(
                    "Shipper IDs must not be null"
            );
        }

        if (shipperIds.stream().anyMatch(
                shipperId -> shipperId == null || shipperId <= 0
        )) {
            throw new IllegalArgumentException(
                    "Shipper IDs must be greater than zero"
            );
        }
    }
}