package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.model.AccountSearchCriteria;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.shipper.api.dto.response.ShipperAccountSummaryResponse;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperOnlineStatus;
import com.project.delivery.shipper.api.service.ShipperAccountSearchService;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.mapper.ShipperAccountSummaryMapper;
import com.project.delivery.shipper.internal.repository.ShipperAccountSpecifications;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShipperAccountSearchServiceImpl implements ShipperAccountSearchService {

    private final ShipperRepository shipperRepository;
    private final ShipperAccountSummaryMapper accountSummaryMapper;

    @Override
    @Transactional(readOnly = true)
    public PagedData<ShipperAccountSummaryResponse> search(
            String keyword,
            ShipperAccessStatus status,
            ShipperOnboardingStatus onboardingStatus,
            ShipperOnlineStatus onlineStatus,
            int page,
            int size
    ) {
        AccountSearchCriteria criteria = AccountSearchCriteria.of(keyword, page, size);

        Page<Shipper> shippers = shipperRepository.findAll(
                ShipperAccountSpecifications.from(criteria, status, onboardingStatus, onlineStatus),
                criteria.pageRequest()
        );

        return PagedData.<ShipperAccountSummaryResponse>builder()
                .page(shippers.getNumber())
                .size(shippers.getSize())
                .totalElements(shippers.getTotalElements())
                .totalPages(shippers.getTotalPages())
                .content(shippers.getContent().stream().map(accountSummaryMapper::toSummary).toList())
                .build();
    }
}
