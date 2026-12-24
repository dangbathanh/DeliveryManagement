package com.project.delivery.location.internal.service.impl;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.RedisGeoSearchResult;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.location.api.model.NearbyShipperLocation;
import com.project.delivery.location.api.service.NearbyShipperLocationQueryService;
import com.project.delivery.location.internal.model.ShipperLiveLocation;
import com.project.delivery.location.internal.util.ShipperLocationRedisKeyFactory;
import com.project.delivery.routing.api.model.RoutePoint;
import com.project.delivery.shipper.api.service.ShipperStatusQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NearbyShipperLocationQueryServiceImpl
        implements NearbyShipperLocationQueryService {

    private final RedisService redisService;
    private final ShipperStatusQueryService shipperStatusQueryService;

    @Override
    public List<NearbyShipperLocation> findNearby(
            RoutePoint center,
            double radiusKilometers,
            int limit
    ) {
        // Kiểm tra tọa độ, bán kính và số lượng cần lấy
        validateSearchRequest(
                center,
                radiusKilometers,
                limit
        );

        // Lấy dư ra, vì bước sau còn loại bớt
        int searchLimit = calculateSearchLimit(limit);

        // Tìm trong Redis GEO các Shipper quanh điểm lấy hàng, gần nhất trước
        List<RedisGeoSearchResult> geoResults =
                redisService.searchGeoLocations(
                        ShipperLocationRedisKeyFactory
                                .candidateGeoKey(),
                        center.longitude().doubleValue(),
                        center.latitude().doubleValue(),
                        radiusKilometers * 1_000,
                        searchLimit
                );

        if (geoResults.isEmpty()) {
            return List.of();
        }

        // Gom theo Shipper ID, giữ thứ tự khoảng cách
        LinkedHashMap<Long, RedisGeoSearchResult>
                geoResultsByShipperId =
                mapGeoResultsByShipperId(geoResults);

        // Đọc vị trí chi tiết của từng người từ Redis
        Map<String, ShipperLiveLocation> locationsByKey =
                loadLocations(
                        geoResultsByShipperId.keySet()
                );

        Instant now = Instant.now();

        // Chỉ giữ người có vị trí còn mới
        Map<Long, ShipperLiveLocation> validLocations =
                collectValidLocations(
                        geoResultsByShipperId.keySet(),
                        locationsByKey,
                        now
                );

        // Xóa vị trí cũ khỏi Redis GEO
        removeStaleGeoMembers(
                geoResultsByShipperId.keySet(),
                validLocations.keySet()
        );

        if (validLocations.isEmpty()) {
            return List.of();
        }

        // [shipper] Hỏi DB ai đang hoạt động, đã duyệt và online
        Set<Long> activeAndOnlineShipperIds =
                shipperStatusQueryService
                        .findActiveAndOnlineShipperIds(
                                validLocations.keySet()
                        );

        // Xóa vị trí của người không còn hoạt động khỏi Redis
        removeInactiveCandidateLocations(
                validLocations.keySet(),
                activeAndOnlineShipperIds
        );

        // Ghép kết quả theo thứ tự gần đến xa, cắt đúng số lượng cần
        return buildResult(
                geoResultsByShipperId,
                validLocations,
                activeAndOnlineShipperIds,
                limit
        );
    }

    private LinkedHashMap<Long, RedisGeoSearchResult>
    mapGeoResultsByShipperId(
            List<RedisGeoSearchResult> geoResults
    ) {
        LinkedHashMap<Long, RedisGeoSearchResult> results =
                new LinkedHashMap<>();

        for (RedisGeoSearchResult geoResult : geoResults) {
            Long shipperId = parseShipperId(
                    geoResult.member()
            );

            results.put(shipperId, geoResult);
        }

        return results;
    }

    private Map<String, ShipperLiveLocation> loadLocations(
            Set<Long> shipperIds
    ) {
        List<String> dataKeys = shipperIds.stream()
                .map(
                        ShipperLocationRedisKeyFactory
                                ::candidateDataKey
                )
                .toList();

        return redisService.getAll(
                dataKeys,
                ShipperLiveLocation.class
        );
    }

    private Map<Long, ShipperLiveLocation>
    collectValidLocations(
            Set<Long> shipperIds,
            Map<String, ShipperLiveLocation> locationsByKey,
            Instant now
    ) {
        Map<Long, ShipperLiveLocation> validLocations =
                new LinkedHashMap<>();

        for (Long shipperId : shipperIds) {
            String dataKey =
                    ShipperLocationRedisKeyFactory
                            .candidateDataKey(shipperId);

            ShipperLiveLocation location =
                    locationsByKey.get(dataKey);

            if (!isValidLocation(
                    shipperId,
                    location,
                    now
            )) {
                continue;
            }

            validLocations.put(shipperId, location);
        }

        return validLocations;
    }

    private boolean isValidLocation(
            Long expectedShipperId,
            ShipperLiveLocation location,
            Instant now
    ) {
        if (location == null
                || location.shipperId() == null
                || location.updatedAt() == null) {
            return false;
        }

        if (!expectedShipperId.equals(
                location.shipperId()
        )) {
            return false;
        }

        Instant expiresAt = location.updatedAt().plus(
                BaseConstant.SHIPPER_CANDIDATE_LOCATION_TTL
        );

        return expiresAt.isAfter(now);
    }

    private void removeStaleGeoMembers(
            Set<Long> searchedShipperIds,
            Set<Long> validShipperIds
    ) {
        List<String> staleMembers =
                searchedShipperIds.stream()
                        .filter(
                                shipperId ->
                                        !validShipperIds.contains(
                                                shipperId
                                        )
                        )
                        .map(
                                ShipperLocationRedisKeyFactory
                                        ::candidateMember
                        )
                        .toList();

        redisService.removeGeoLocations(
                ShipperLocationRedisKeyFactory
                        .candidateGeoKey(),
                staleMembers
        );
    }

    private void removeInactiveCandidateLocations(
            Set<Long> validLocationShipperIds,
            Set<Long> activeAndOnlineShipperIds
    ) {
        Set<Long> inactiveShipperIds =
                validLocationShipperIds.stream()
                        .filter(
                                shipperId ->
                                        !activeAndOnlineShipperIds
                                                .contains(shipperId)
                        )
                        .collect(Collectors.toSet());

        if (inactiveShipperIds.isEmpty()) {
            return;
        }

        List<String> inactiveMembers =
                inactiveShipperIds.stream()
                        .map(
                                ShipperLocationRedisKeyFactory
                                        ::candidateMember
                        )
                        .toList();

        List<String> inactiveDataKeys =
                inactiveShipperIds.stream()
                        .map(
                                ShipperLocationRedisKeyFactory
                                        ::candidateDataKey
                        )
                        .toList();

        redisService.removeGeoLocations(
                ShipperLocationRedisKeyFactory
                        .candidateGeoKey(),
                inactiveMembers
        );

        redisService.deleteAll(inactiveDataKeys);
    }

    private List<NearbyShipperLocation> buildResult(
            LinkedHashMap<Long, RedisGeoSearchResult>
                    geoResultsByShipperId,
            Map<Long, ShipperLiveLocation> validLocations,
            Set<Long> activeAndOnlineShipperIds,
            int limit
    ) {
        List<NearbyShipperLocation> results =
                new ArrayList<>(limit);

        for (Map.Entry<Long, RedisGeoSearchResult> entry
                : geoResultsByShipperId.entrySet()) {
            Long shipperId = entry.getKey();

            if (!activeAndOnlineShipperIds.contains(shipperId)) {
                continue;
            }

            ShipperLiveLocation location =
                    validLocations.get(shipperId);

            if (location == null) {
                continue;
            }

            results.add(
                    new NearbyShipperLocation(
                            shipperId,
                            location.latitude(),
                            location.longitude(),
                            entry.getValue()
                                    .distanceMeters(),
                            location.updatedAt()
                    )
            );

            if (results.size() == limit) {
                break;
            }
        }

        return List.copyOf(results);
    }

    private int calculateSearchLimit(int requestedLimit) {
        return requestedLimit
                * BaseConstant
                .SHIPPER_LOCATION_SEARCH_OVERSAMPLING_FACTOR;
    }

    private Long parseShipperId(String member) {
        try {
            Long shipperId = Long.valueOf(member);

            if (shipperId <= 0) {
                throw new NumberFormatException();
            }

            return shipperId;
        } catch (NumberFormatException exception) {
            throw new BusinessException(
                    ErrorCode.SYSTEM_ERROR
            );
        }
    }

    private void validateSearchRequest(
            RoutePoint center,
            double radiusKilometers,
            int limit
    ) {
        if (center == null
                || !isValidLatitude(center.latitude())
                || !isValidLongitude(center.longitude())
                || !Double.isFinite(radiusKilometers)
                || radiusKilometers <= 0
                || radiusKilometers
                > BaseConstant
                .SHIPPER_LOCATION_MAX_RADIUS_KILOMETERS
                || limit <= 0
                || limit
                > BaseConstant.SHIPPER_LOCATION_MAX_RESULT) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.SHIPPER_LOCATION_SEARCH_INVALID
            );
        }
    }

    private boolean isValidLatitude(BigDecimal latitude) {
        return latitude != null
                && latitude.compareTo(
                BaseConstant.MIN_LATITUDE
        ) >= 0
                && latitude.compareTo(
                BaseConstant.MAX_LATITUDE
        ) <= 0;
    }

    private boolean isValidLongitude(BigDecimal longitude) {
        return longitude != null
                && longitude.compareTo(
                BaseConstant.MIN_LONGITUDE
        ) >= 0
                && longitude.compareTo(
                BaseConstant.MAX_LONGITUDE
        ) <= 0;
    }
}