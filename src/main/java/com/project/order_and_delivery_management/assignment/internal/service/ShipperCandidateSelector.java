package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.location.api.model.NearbyShipperLocation;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Component
public class ShipperCandidateSelector {

    private static final Comparator<NearbyShipperLocation>
            CANDIDATE_RANKING =
            Comparator.comparingDouble(
                    NearbyShipperLocation::distanceMeters
            ).thenComparing(
                    NearbyShipperLocation::shipperId
            );

    public List<NearbyShipperLocation> selectAvailable(
            List<NearbyShipperLocation> candidates,
            Set<Long> excludedShipperIds
    ) {
        requireSelectionInput(candidates, excludedShipperIds);

        return candidates.stream()
                .filter(candidate ->
                        !excludedShipperIds.contains(
                                candidate.shipperId()
                        )
                )
                .sorted(CANDIDATE_RANKING)
                .toList();
    }

    private void requireSelectionInput(
            List<NearbyShipperLocation> candidates,
            Set<Long> excludedShipperIds
    ) {
        if (candidates == null || excludedShipperIds == null) {
            throw new IllegalArgumentException(
                    "Candidate selection input must not be null"
            );
        }
    }
}