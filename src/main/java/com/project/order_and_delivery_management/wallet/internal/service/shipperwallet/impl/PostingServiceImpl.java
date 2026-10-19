package com.project.order_and_delivery_management.wallet.internal.service.shipperwallet.impl;

import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.constant.WalletAccountType;
import com.project.order_and_delivery_management.core.constant.WalletEntryType;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.wallet.api.dto.request.WalletPostingCommand;
import com.project.order_and_delivery_management.wallet.api.dto.response.WalletPostingResult;
import com.project.order_and_delivery_management.wallet.api.service.ShipperWalletPostingService;
import com.project.order_and_delivery_management.wallet.internal.entity.ShipperWallet;
import com.project.order_and_delivery_management.wallet.internal.entity.ShipperWalletEntry;
import com.project.order_and_delivery_management.wallet.internal.repository.ShipperWalletEntryRepository;
import com.project.order_and_delivery_management.wallet.internal.repository.ShipperWalletRepository;
import com.project.order_and_delivery_management.wallet.internal.service.shipperwallet.ProvisioningTransactionalService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class PostingServiceImpl
        implements ShipperWalletPostingService {

    private final ShipperWalletRepository walletRepository;
    private final ShipperWalletEntryRepository entryRepository;
    private final ProvisioningTransactionalService provisioningService;

    @Override
    public WalletPostingResult creditAvailable(
            WalletPostingCommand command
    ) {
        return post(
                WalletEntryType.CREDIT_AVAILABLE,
                command
        );
    }

    @Override
    public WalletPostingResult debitAvailable(
            WalletPostingCommand command
    ) {
        return post(
                WalletEntryType.DEBIT_AVAILABLE,
                command
        );
    }

    @Override
    public WalletPostingResult hold(
            WalletPostingCommand command
    ) {
        return post(
                WalletEntryType.HOLD,
                command
        );
    }

    @Override
    public WalletPostingResult releaseHeld(
            WalletPostingCommand command
    ) {
        return post(
                WalletEntryType.RELEASE_HOLD,
                command
        );
    }

    @Override
    public WalletPostingResult captureHeld(
            WalletPostingCommand command
    ) {
        return post(
                WalletEntryType.CAPTURE_HOLD,
                command
        );
    }

    private WalletPostingResult post(
            WalletEntryType type,
            WalletPostingCommand command
    ) {
        validateCommand(command);

        String operationKey =
                command.operationKey().trim();

        ShipperWallet wallet =
                lockOrProvisionWallet(command.shipperId());

        requireValidWallet(wallet, command);

        ShipperWalletEntry existingEntry =
                entryRepository
                        .findByWalletIdAndOperationKey(
                                wallet.getId(),
                                operationKey
                        )
                        .orElse(null);

        if (existingEntry != null) {
            return replay(
                    wallet,
                    existingEntry,
                    type,
                    command
            );
        }

        requireSufficientBalance(
                wallet,
                type,
                command.amount(),
                command.accountType()
        );

        apply(wallet, type, command);

        ShipperWalletEntry entry =
                ShipperWalletEntry.create(
                        wallet.getId(),
                        command.accountType(),
                        type,
                        command.amount(),
                        command.currency(),
                        wallet.getAvailableBalance(command.accountType()),
                        wallet.getHeldBalance(command.accountType()),
                        operationKey,
                        command.referenceType(),
                        command.referenceId(),
                        command.occurredAt()
                );

        entry = entryRepository.saveAndFlush(entry);

        return toResult(wallet, entry, false);
    }

    private ShipperWallet lockOrProvisionWallet(
            Long shipperId
    ) {
        DataIntegrityViolationException provisioningFailure =
                null;

        try {
            provisioningService.provisionIfAbsent(
                    shipperId
            );
        } catch (DataIntegrityViolationException exception) {
            provisioningFailure = exception;
        }

        ShipperWallet wallet = walletRepository
                .findByShipperIdForUpdate(shipperId)
                .orElse(null);

        if (wallet != null) {
            return wallet;
        }

        if (provisioningFailure != null) {
            throw provisioningFailure;
        }

        throw new IllegalStateException(
                "Provisioned Shipper wallet was not found"
        );
    }

    private WalletPostingResult replay(
            ShipperWallet wallet,
            ShipperWalletEntry existingEntry,
            WalletEntryType type,
            WalletPostingCommand command
    ) {
        if (!existingEntry.matches(
                command.accountType(),
                type,
                command.amount(),
                command.currency(),
                command.referenceType(),
                command.referenceId(),
                command.occurredAt()
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode
                            .SHIPPER_WALLET_OPERATION_REPLAY_MISMATCH
            );
        }

        return toResult(
                wallet,
                existingEntry,
                true
        );
    }

    private void requireSufficientBalance(
            ShipperWallet wallet,
            WalletEntryType type,
            Long amount,
            WalletAccountType accountType
    ) {
        if (requiresAvailableBalance(type)
                && !wallet.hasAvailableBalance(
                accountType,
                amount
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode
                            .SHIPPER_WALLET_AVAILABLE_BALANCE_INSUFFICIENT
            );
        }

        if (requiresHeldBalance(type)
                && !wallet.hasHeldBalance(
                accountType,
                amount
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode
                            .SHIPPER_WALLET_HELD_BALANCE_INSUFFICIENT
            );
        }
    }

    private boolean requiresAvailableBalance(
            WalletEntryType type
    ) {
        return type == WalletEntryType.DEBIT_AVAILABLE
                || type == WalletEntryType.HOLD;
    }

    private boolean requiresHeldBalance(
            WalletEntryType type
    ) {
        return type == WalletEntryType.RELEASE_HOLD
                || type == WalletEntryType.CAPTURE_HOLD;
    }

    private void apply(
            ShipperWallet wallet,
            WalletEntryType type,
            WalletPostingCommand command
    ) {
        switch (type) {
            case CREDIT_AVAILABLE ->
                    wallet.creditAvailable(
                            command.accountType(),
                            command.amount(),
                            command.currency()
                    );

            case DEBIT_AVAILABLE ->
                    wallet.debitAvailable(
                            command.accountType(),
                            command.amount(),
                            command.currency()
                    );

            case HOLD ->
                    wallet.hold(
                            command.accountType(),
                            command.amount(),
                            command.currency()
                    );

            case RELEASE_HOLD ->
                    wallet.releaseHeld(
                            command.accountType(),
                            command.amount(),
                            command.currency()
                    );

            case CAPTURE_HOLD ->
                    wallet.captureHeld(
                            command.accountType(),
                            command.amount(),
                            command.currency()
                    );
        }
    }

    private WalletPostingResult toResult(
            ShipperWallet wallet,
            ShipperWalletEntry entry,
            boolean replayed
    ) {
        return new WalletPostingResult(
                entry.getId(),
                wallet.getId(),
                wallet.getShipperId(),
                entry.getAccountType(),
                entry.getType(),
                entry.getAmount(),
                entry.getCurrency(),
                entry.getAvailableBalanceAfter(),
                entry.getHeldBalanceAfter(),
                entry.getOperationKey(),
                entry.getReferenceType(),
                entry.getReferenceId(),
                entry.getOccurredAt(),
                replayed
        );
    }

    private void requireValidWallet(
            ShipperWallet wallet,
            WalletPostingCommand command
    ) {
        boolean valid =
                wallet.getId() != null
                        && wallet.getId() > 0
                        && wallet.getShipperId().equals(
                        command.shipperId()
                )
                        && wallet.getCurrency().equals(
                        command.currency()
                )
                        && wallet.getEarningsAvailableBalance() != null
                        && wallet.getEarningsAvailableBalance() >= 0
                        && wallet.getEarningsHeldBalance() != null
                        && wallet.getEarningsHeldBalance() >= 0
                        && wallet.getOperatingAvailableBalance() != null
                        && wallet.getOperatingAvailableBalance() >= 0
                        && wallet.getOperatingHeldBalance() != null
                        && wallet.getOperatingHeldBalance() >= 0;

        if (!valid) {
            throw new IllegalStateException(
                    "Stored Shipper wallet snapshot is invalid"
            );
        }
    }

    private void validateCommand(
            WalletPostingCommand command
    ) {
        if (command == null
                || command.shipperId() == null
                || command.shipperId() <= 0
                || command.accountType() == null
                || command.amount() == null
                || command.amount() <= 0
                || !BaseConstant.VND_CURRENCY.equals(
                command.currency()
        )
                || command.operationKey() == null
                || command.operationKey().isBlank()
                || command.operationKey()
                .trim()
                .length()
                > BaseConstant.WALLET_OPERATION_KEY_MAX_LENGTH
                || command.referenceType() == null
                || command.referenceId() == null
                || command.referenceId() <= 0
                || command.occurredAt() == null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.SHIPPER_WALLET_OPERATION_INVALID
            );
        }
    }
}
