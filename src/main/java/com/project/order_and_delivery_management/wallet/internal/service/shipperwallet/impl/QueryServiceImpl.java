package com.project.order_and_delivery_management.wallet.internal.service.shipperwallet.impl;

import com.project.order_and_delivery_management.core.model.PagedData;
import com.project.order_and_delivery_management.wallet.api.dto.response.ShipperWalletBalanceResponse;
import com.project.order_and_delivery_management.wallet.api.dto.response.ShipperWalletEntryResponse;
import com.project.order_and_delivery_management.wallet.api.service.ShipperWalletQueryService;
import com.project.order_and_delivery_management.wallet.internal.entity.ShipperWallet;
import com.project.order_and_delivery_management.wallet.internal.entity.ShipperWalletEntry;
import com.project.order_and_delivery_management.wallet.internal.mapper.ShipperWalletMapper;
import com.project.order_and_delivery_management.wallet.internal.model.ShipperWalletEntryCriteria;
import com.project.order_and_delivery_management.wallet.internal.repository.ShipperWalletEntryRepository;
import com.project.order_and_delivery_management.wallet.internal.repository.ShipperWalletRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class QueryServiceImpl
        implements ShipperWalletQueryService {

    private final ShipperWalletRepository walletRepository;
    private final ShipperWalletEntryRepository entryRepository;
    private final ShipperWalletMapper walletMapper;

    @Override
    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public ShipperWalletBalanceResponse getBalance(
            Long shipperId
    ) {
        validateShipperId(shipperId);

        return walletRepository
                .findByShipperId(shipperId)
                .map(walletMapper::toBalanceResponse)
                .orElseGet(
                        walletMapper::zeroBalanceResponse
                );
    }

    @Override
    @Transactional(
            readOnly = true,
            isolation = Isolation.REPEATABLE_READ
    )
    public PagedData<ShipperWalletEntryResponse> getEntries(
            Long shipperId,
            int page,
            int size
    ) {
        ShipperWalletEntryCriteria criteria =
                ShipperWalletEntryCriteria.of(
                        shipperId,
                        page,
                        size
                );

        ShipperWallet wallet = walletRepository
                .findByShipperId(shipperId)
                .orElse(null);

        if (wallet == null) {
            return emptyPage(criteria);
        }

        Page<ShipperWalletEntry> entries =
                entryRepository
                        .findByWalletIdOrderByOccurredAtDescIdDesc(
                                wallet.getId(),
                                criteria.pageRequest()
                        );

        List<ShipperWalletEntryResponse> content =
                entries.getContent()
                        .stream()
                        .map(walletMapper::toEntryResponse)
                        .toList();

        return PagedData
                .<ShipperWalletEntryResponse>builder()
                .page(entries.getNumber())
                .size(entries.getSize())
                .totalElements(entries.getTotalElements())
                .totalPages(entries.getTotalPages())
                .content(content)
                .build();
    }

    private PagedData<ShipperWalletEntryResponse> emptyPage(
            ShipperWalletEntryCriteria criteria
    ) {
        return PagedData
                .<ShipperWalletEntryResponse>builder()
                .page(criteria.page())
                .size(criteria.size())
                .totalElements(0)
                .totalPages(0)
                .content(List.of())
                .build();
    }

    private void validateShipperId(Long shipperId) {
        if (shipperId == null || shipperId <= 0) {
            throw new IllegalArgumentException(
                    "Shipper ID must be greater than zero"
            );
        }
    }
}