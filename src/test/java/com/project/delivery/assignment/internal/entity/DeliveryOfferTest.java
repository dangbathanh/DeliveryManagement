package com.project.delivery.assignment.internal.entity;

import com.project.delivery.core.constant.DeliveryOfferStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeliveryOfferTest {

    private static final Instant OFFERED_AT = Instant.parse("2026-12-23T03:00:00Z");

    @Test
    void displayExpiry_isBeforeServerExpiry_soLateAcceptIsStillValid() {
        DeliveryOffer offer = offerExpiringAfter(23);

        assertEquals(OFFERED_AT.plusSeconds(20), offer.getDisplayExpiresAt());

        offer.accept(OFFERED_AT.plusSeconds(22));

        assertEquals(DeliveryOfferStatus.ACCEPTED, offer.getStatus());
    }

    @Test
    void offer_expiresAfterGracePeriod() {
        DeliveryOffer offer = offerExpiringAfter(23);

        assertFalse(offer.isExpiredAt(OFFERED_AT.plusSeconds(22)));
        assertTrue(offer.isExpiredAt(OFFERED_AT.plusSeconds(23)));
    }

    @Test
    void displayExpiry_neverExceedsServerExpiry_nearSearchDeadline() {
        DeliveryOffer offer = offerExpiringAfter(5);

        assertEquals(OFFERED_AT.plusSeconds(5), offer.getDisplayExpiresAt());
    }

    private static DeliveryOffer offerExpiringAfter(long seconds) {
        return DeliveryOffer.create(
                1L, 2L, 3L, 100, OFFERED_AT, OFFERED_AT, OFFERED_AT.plusSeconds(seconds));
    }
}
