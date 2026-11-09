package com.project.delivery.routing.internal.mapper;

import com.project.delivery.core.constant.RoutingTravelMode;
import com.project.delivery.routing.api.dto.request.GoogleComputeRoutesRequest;
import com.project.delivery.routing.api.dto.request.RouteCalculationRequest;
import com.project.delivery.routing.api.model.RoutePoint;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface GoogleRoutesMapper {

    default GoogleComputeRoutesRequest toGoogleRequest(RouteCalculationRequest request) {
        return new GoogleComputeRoutesRequest(
                toWaypoint(request.origin()),
                toWaypoint(request.destination()),
                toGoogleTravelMode(request.travelMode())
        );
    }

    private GoogleComputeRoutesRequest.Waypoint toWaypoint(RoutePoint point) {
        GoogleComputeRoutesRequest.LatLng latLng =
                new GoogleComputeRoutesRequest.LatLng(point.latitude(), point.longitude());

        GoogleComputeRoutesRequest.Location location =
                new GoogleComputeRoutesRequest.Location(latLng);

        return new GoogleComputeRoutesRequest.Waypoint(location);
    }

    private String toGoogleTravelMode(RoutingTravelMode travelMode) {
        return switch (travelMode) {
            case TWO_WHEELER -> "TWO_WHEELER";
            case DRIVE -> "DRIVE";
        };
    }
}