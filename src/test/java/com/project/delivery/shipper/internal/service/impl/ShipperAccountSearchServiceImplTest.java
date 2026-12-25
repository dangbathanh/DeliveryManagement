package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.model.PagedData;
import com.project.delivery.shipper.api.dto.response.ShipperAccountSummaryResponse;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.mapper.ShipperAccountSummaryMapper;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ShipperAccountSearchServiceImplTest {

    private final ShipperRepository shipperRepository = mock();
    private final ShipperAccountSearchServiceImpl service = new ShipperAccountSearchServiceImpl(
            shipperRepository, Mappers.getMapper(ShipperAccountSummaryMapper.class));

    @Test
    void search_returnsPagedAccountSummaries() {
        Shipper shipper = Shipper.builder()
                .fullName("Binh")
                .phoneNumber("0900000002")
                .email("binh@example.test")
                .licensePlate("59A1-12345")
                .onboardingStatus(ShipperOnboardingStatus.APPROVED)
                .onlineStatus(ShipperOnlineStatus.ONLINE)
                .build();
        shipper.setId(9L);
        PageRequest pageRequest = PageRequest.of(0, 20, Sort.by(Sort.Order.desc("id")));
        when(shipperRepository.findAll(ArgumentMatchers.<Specification<Shipper>>any(), eq(pageRequest)))
                .thenReturn(new PageImpl<>(List.of(shipper), pageRequest, 1));

        PagedData<ShipperAccountSummaryResponse> result = service.search(
                "59A1", null, ShipperOnboardingStatus.APPROVED, ShipperOnlineStatus.ONLINE, 0, 20);

        assertEquals(1, result.getTotalPages());
        assertEquals(
                List.of(new ShipperAccountSummaryResponse(
                        9L,
                        "Binh",
                        "0900000002",
                        "binh@example.test",
                        "59A1-12345",
                        ShipperAccessStatus.ACTIVE,
                        ShipperOnboardingStatus.APPROVED,
                        ShipperOnlineStatus.ONLINE,
                        null,
                        null,
                        null
                )),
                result.getContent()
        );
    }
}
