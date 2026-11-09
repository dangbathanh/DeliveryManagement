package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.api.dto.response.ShipperOperationalStatisticsResponse;
import com.project.delivery.shipper.api.service.ShipperOperationalStatisticsService;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.internal.repository.ShipperOnlineStatusCountProjection;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipperOperationalStatisticsServiceImpl
        implements ShipperOperationalStatisticsService {

    private final ShipperRepository shipperRepository;

    @Override
    public ShipperOperationalStatisticsResponse getStatistics() {
        Map<ShipperOnlineStatus, Long> counts = emptyCounts();

        for (ShipperOnlineStatusCountProjection projection
                : shipperRepository.countByOnlineStatus(
                        ShipperAccessStatus.ACTIVE,
                        ShipperOnboardingStatus.APPROVED
                )) {
            counts.put(
                    projection.getOnlineStatus(),
                    projection.getTotal()
            );
        }

        long online = counts.get(ShipperOnlineStatus.ONLINE);
        long offline = counts.get(ShipperOnlineStatus.OFFLINE);

        return new ShipperOperationalStatisticsResponse(
                Math.addExact(online, offline),
                online,
                offline
        );
    }

    private Map<ShipperOnlineStatus, Long> emptyCounts() {
        Map<ShipperOnlineStatus, Long> counts =
                new EnumMap<>(ShipperOnlineStatus.class);

        for (ShipperOnlineStatus status : ShipperOnlineStatus.values()) {
            counts.put(status, 0L);
        }

        return counts;
    }
}
