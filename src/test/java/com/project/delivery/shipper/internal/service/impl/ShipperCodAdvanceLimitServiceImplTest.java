package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.shipper.api.dto.request.UpdateCodAdvanceLimitRequest;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShipperCodAdvanceLimitServiceImplTest {

    private static final Long SHIPPER_ID = 1L;

    private final ShipperRepository shipperRepository = mock();
    private final ShipperCodAdvanceLimitServiceImpl service =
            new ShipperCodAdvanceLimitServiceImpl(shipperRepository);

    @Test
    void getLimit_whenNeverSet_returnsZero() {
        when(shipperRepository.findById(SHIPPER_ID)).thenReturn(Optional.of(Shipper.builder().build()));

        assertEquals(0L, service.getLimit(SHIPPER_ID).amount());
    }

    @Test
    void updateLimit_changesLockedShipper() {
        Shipper shipper = Shipper.builder().build();
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID)).thenReturn(Optional.of(shipper));

        assertEquals(500_000L, service.updateLimit(
                SHIPPER_ID, new UpdateCodAdvanceLimitRequest(500_000L)).amount());
        assertEquals(500_000L, shipper.getCodAdvanceLimit());
    }

    @Test
    void updateLimit_whenShipperIsMissing_isRejected() {
        when(shipperRepository.findByIdForUpdate(SHIPPER_ID)).thenReturn(Optional.empty());

        BusinessException error = assertThrows(BusinessException.class, () -> service.updateLimit(
                SHIPPER_ID, new UpdateCodAdvanceLimitRequest(500_000L)));

        assertEquals(ShipperErrorCode.SHIPPER_NOT_FOUND, error.getCode());
    }

    @Test
    void request_acceptsOnlyAmountsWithinOrderCodLimit() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            assertEquals(0, violations(validator, 0L));
            assertEquals(0, violations(validator, 1_000_000L));
            assertEquals(1, violations(validator, null));
            assertEquals(1, violations(validator, -1L));
            assertEquals(1, violations(validator, 1_000_001L));
        }
    }

    private static int violations(Validator validator, Long amount) {
        return validator.validate(new UpdateCodAdvanceLimitRequest(amount)).size();
    }
}
