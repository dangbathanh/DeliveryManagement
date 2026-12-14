package com.project.delivery.routing.internal.service.impl;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.exception.RoutingProviderException;
import com.project.delivery.routing.api.dto.RouteCalculationResult;
import com.project.delivery.routing.api.dto.request.GoogleComputeRoutesRequest;
import com.project.delivery.routing.api.dto.request.RouteCalculationRequest;
import com.project.delivery.routing.api.dto.response.GoogleComputeRoutesResponse;
import com.project.delivery.routing.api.service.RouteCalculationService;
import com.project.delivery.routing.internal.client.GoogleRoutesClient;
import com.project.delivery.routing.internal.mapper.GoogleRoutesMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GoogleRouteCalculationServiceImpl implements RouteCalculationService {

    private final GoogleRoutesClient googleRoutesClient;
    private final GoogleRoutesMapper googleRoutesMapper;

    @Override
    public RouteCalculationResult calculate(RouteCalculationRequest request) {

        GoogleComputeRoutesRequest googleRequest = googleRoutesMapper.toGoogleRequest(request);
        GoogleComputeRoutesResponse googleResponse = googleRoutesClient.computeRoutes(googleRequest);
        GoogleComputeRoutesResponse.Route route = getFirstRoute(googleResponse);

        long distanceMeters = getDistanceMeters(route);
        long durationSeconds = parseDurationSeconds(route.duration());

        return new RouteCalculationResult(distanceMeters, durationSeconds);
    }

    private GoogleComputeRoutesResponse.Route getFirstRoute(GoogleComputeRoutesResponse response) {
        List<GoogleComputeRoutesResponse.Route> routes = response.routes();

        if (routes == null || routes.isEmpty()) {
            throw new BusinessException(ErrorCode.ROUTE_NOT_FOUND);
        }

        return routes.getFirst();
    }

    private long getDistanceMeters(GoogleComputeRoutesResponse.Route route) {
        if (route == null || route.distanceMeters() == null || route.distanceMeters() < 0) {
            throw new RoutingProviderException("Google Routes returned an invalid distance");
        }

        return route.distanceMeters();
    }

    private long parseDurationSeconds(String duration) {
        if (duration == null || duration.isBlank() || !duration.endsWith("s")) {
            throw new RoutingProviderException("Google Routes returned an invalid duration");
        }

        try {
            BigDecimal seconds = new BigDecimal(duration.substring(0, duration.length() - 1));

            if (seconds.signum() < 0) {
                throw new RoutingProviderException("Google Routes returned a negative duration");
            }

            return seconds.setScale(0, RoundingMode.CEILING).longValueExact();
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new RoutingProviderException(
                    "Google Routes returned an invalid duration",
                    exception
            );
        }
    }
}