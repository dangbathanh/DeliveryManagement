package com.project.delivery.location.internal.service.impl;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.location.api.dto.request.UpdateShipperLocationRequest;
import com.project.delivery.location.api.dto.response.ShipperLocationResponse;
import com.project.delivery.location.internal.model.ShipperLiveLocation;
import com.project.delivery.location.internal.service.ShipperLocationService;
import com.project.delivery.location.internal.util.ShipperLocationRedisKeyFactory;
import com.project.delivery.shipper.api.service.ShipperStatusQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ShipperLocationServiceImpl
        implements ShipperLocationService {

    private final RedisService redisService;
    private final ShipperStatusQueryService shipperStatusQueryService;

    @Override
    public ShipperLocationResponse updateLocation(
            AccountType domain,
            Long shipperId,
            UpdateShipperLocationRequest request
    ) {
        validateDomain(domain);
        validateShipperId(shipperId);
        validateRequest(request);

        if (!shipperStatusQueryService.isActiveAndOnline(shipperId)) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.SHIPPER_LOCATION_UPDATE_NOT_ALLOWED
            );
        }

        Instant now = Instant.now();

        ShipperLiveLocation location = new ShipperLiveLocation(
                shipperId,
                request.latitude(),
                request.longitude(),
                request.accuracyMeters(),
                now
        );

        String geoKey =
                ShipperLocationRedisKeyFactory.candidateGeoKey();

        String member =
                ShipperLocationRedisKeyFactory
                        .candidateMember(shipperId);

        String dataKey =
                ShipperLocationRedisKeyFactory
                        .candidateDataKey(shipperId);

        redisService.addGeoLocation(
                geoKey,
                member,
                request.longitude().doubleValue(),
                request.latitude().doubleValue()
        );

        redisService.set(
                dataKey,
                location,
                BaseConstant.SHIPPER_CANDIDATE_LOCATION_TTL
        );

        return new ShipperLocationResponse(
                location.latitude(),
                location.longitude(),
                location.accuracyMeters(),
                location.updatedAt(),
                location.updatedAt().plus(
                        BaseConstant.SHIPPER_CANDIDATE_LOCATION_TTL
                )
        );
    }

    @Override
    public void removeCandidateLocation(Long shipperId) {
        validateShipperId(shipperId);

        redisService.removeGeoLocation(
                ShipperLocationRedisKeyFactory.candidateGeoKey(),
                ShipperLocationRedisKeyFactory
                        .candidateMember(shipperId)
        );

        redisService.delete(
                ShipperLocationRedisKeyFactory
                        .candidateDataKey(shipperId)
        );
    }

    private void validateDomain(AccountType domain) {
        if (domain != AccountType.SHIPPER) {
            throw new BusinessException(
                    HttpStatus.FORBIDDEN,
                    ErrorCode.ACCESS_DENIED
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

    private void validateRequest(
            UpdateShipperLocationRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Shipper location request must not be null"
            );
        }
    }
}