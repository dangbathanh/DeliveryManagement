package com.project.delivery.pricing.internal.service.impl;

import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.pricing.api.dto.request.DistanceTierRequest;
import com.project.delivery.pricing.api.dto.request.UpdateShippingRateCardRequest;
import com.project.delivery.pricing.internal.entity.ShippingRateCard;
import com.project.delivery.pricing.internal.mapper.ShippingRateCardMapper;
import com.project.delivery.pricing.internal.repository.ShippingPricingConfigurationRepository;
import com.project.delivery.pricing.internal.repository.ShippingRateCardRepository;
import com.project.delivery.pricing.internal.service.ShippingRateCardValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminShippingRateCardServiceImplTest {

    private static final Long RATE_CARD_ID = 1L;
    private static final Long ADMIN_ID = 2L;

    private final ShippingRateCardRepository rateCardRepository = mock();
    private final ShippingPricingConfigurationRepository configurationRepository = mock();
    private final ShippingRateCardValidator validator = mock();
    private final AdminShippingRateCardServiceImpl service = new AdminShippingRateCardServiceImpl(
            rateCardRepository,
            configurationRepository,
            Mappers.getMapper(ShippingRateCardMapper.class),
            validator
    );

    private ShippingRateCard rateCard;

    @BeforeEach
    void setUp() {
        rateCard = ShippingRateCard.createDraft(DeliveryServiceType.MOTORBIKE, "CODE-1", "Old", 1L);
        ReflectionTestUtils.setField(rateCard, "lockVersion", 3L);
        when(rateCardRepository.findByIdForUpdate(RATE_CARD_ID)).thenReturn(Optional.of(rateCard));
        when(validator.isValid(any())).thenReturn(true);
    }

    @Test
    void updateRateCard_withCurrentVersion_replacesConfiguration() {
        service.updateRateCard(RATE_CARD_ID, ADMIN_ID, request(3L));

        assertEquals("New", rateCard.getName());
        assertEquals(2_000L, rateCard.getDistanceTiers().getFirst().getFromDistanceMeters());
        assertEquals(DeliveryServiceType.MOTORBIKE, rateCard.getServiceType());
    }

    @Test
    void updateRateCard_withStaleVersion_isRejected() {
        BusinessException error = assertThrows(BusinessException.class, () -> service.updateRateCard(
                RATE_CARD_ID, ADMIN_ID, request(2L)));

        assertEquals(ErrorCode.SHIPPING_RATE_CARD_VERSION_CONFLICT, error.getCode());
        assertEquals("Old", rateCard.getName());
    }

    private static UpdateShippingRateCardRequest request(Long lockVersion) {
        return new UpdateShippingRateCardRequest(
                "New",
                2_000L,
                15_000L,
                List.of(new DistanceTierRequest(null, 5_000L)),
                Map.of(),
                Map.of(),
                lockVersion
        );
    }
}
