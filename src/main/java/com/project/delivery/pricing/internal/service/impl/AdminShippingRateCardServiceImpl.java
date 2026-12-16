package com.project.delivery.pricing.internal.service.impl;

import com.project.delivery.core.constant.BaseConstant;
import com.project.delivery.core.constant.DeliveryServiceType;
import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.core.constant.ShippingRateCardStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.pricing.api.dto.request.SaveShippingRateCardRequest;
import com.project.delivery.pricing.api.dto.response.ShippingRateCardDetailResponse;
import com.project.delivery.pricing.api.dto.response.ShippingRateCardSummaryResponse;
import com.project.delivery.pricing.api.service.AdminShippingRateCardService;
import com.project.delivery.pricing.internal.entity.ShippingPricingConfiguration;
import com.project.delivery.pricing.internal.entity.ShippingRateCard;
import com.project.delivery.pricing.internal.mapper.ShippingRateCardMapper;
import com.project.delivery.pricing.internal.repository.ShippingPricingConfigurationRepository;
import com.project.delivery.pricing.internal.repository.ShippingRateCardRepository;
import com.project.delivery.pricing.internal.service.ShippingRateCardValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminShippingRateCardServiceImpl
        implements AdminShippingRateCardService {

    private final ShippingRateCardRepository rateCardRepository;
    private final ShippingPricingConfigurationRepository
            configurationRepository;
    private final ShippingRateCardMapper mapper;
    private final ShippingRateCardValidator validator;

    @Override
    @Transactional(readOnly = true)
    public PagedData<ShippingRateCardSummaryResponse> getRateCards(
            DeliveryServiceType serviceType,
            ShippingRateCardStatus status,
            int page,
            int size
    ) {
        validatePagination(page, size);

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("versionNumber"),
                        Sort.Order.desc("id")
                )
        );

        Page<ShippingRateCard> rateCards = findRateCards(
                serviceType,
                status,
                pageRequest
        );

        return PagedData.<ShippingRateCardSummaryResponse>builder()
                .page(rateCards.getNumber())
                .size(rateCards.getSize())
                .totalElements(rateCards.getTotalElements())
                .totalPages(rateCards.getTotalPages())
                .content(
                        mapper.toSummaryResponses(
                                rateCards.getContent()
                        )
                )
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ShippingRateCardDetailResponse getRateCard(
            Long rateCardId
    ) {
        validateRateCardId(rateCardId);

        ShippingRateCard rateCard =
                rateCardRepository.findById(rateCardId)
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND,
                                ErrorCode.SHIPPING_RATE_CARD_NOT_FOUND
                        ));

        return mapper.toDetailResponse(rateCard);
    }

    @Override
    @Transactional
    public ShippingRateCardDetailResponse createRateCard(
            Long adminId,
            SaveShippingRateCardRequest request
    ) {
        validateAdminId(adminId);
        validateConfiguration(request);

        if (request.lockVersion() != null) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        ShippingPricingConfiguration configuration =
                getConfigurationForUpdate(request.serviceType());

        long versionNumber =
                configuration.allocateVersionNumber();

        String code =
                BaseConstant.SHIPPING_RATE_CARD_CODE_PREFIX
                        + request.serviceType().name()
                        + "-"
                        + String.format(
                        Locale.ROOT,
                        "%04d",
                        versionNumber
                );

        ShippingRateCard rateCard =
                ShippingRateCard.createDraft(
                        request.serviceType(),
                        code,
                        request.name(),
                        versionNumber
                );

        rateCard.replaceConfiguration(
                request.baseDistanceMeters(),
                request.baseFee(),
                mapper.toDistanceTiers(request),
                mapper.toGoodsSurcharges(request),
                mapper.toWeightSurcharges(request)
        );

        rateCard = rateCardRepository.saveAndFlush(rateCard);

        configurationRepository.flush();

        log.info(
                "Shipping rate card created rateCardId={} version={} adminId={}",
                rateCard.getId(),
                versionNumber,
                adminId
        );

        return mapper.toDetailResponse(rateCard);
    }

    @Override
    @Transactional
    public ShippingRateCardDetailResponse updateRateCard(
            Long rateCardId,
            Long adminId,
            SaveShippingRateCardRequest request
    ) {
        validateRateCardId(rateCardId);
        validateAdminId(adminId);
        validateConfiguration(request);

        ShippingRateCard rateCard =
                rateCardRepository.findByIdForUpdate(rateCardId)
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND,
                                ErrorCode.SHIPPING_RATE_CARD_NOT_FOUND
                        ));

        if (rateCard.isNotDraft()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.SHIPPING_RATE_CARD_NOT_EDITABLE,
                    rateCard.getStatus()
            );
        }

        if (rateCard.getServiceType() != request.serviceType()) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }

        if (request.lockVersion() == null
                || !request.lockVersion().equals(
                rateCard.getLockVersion()
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.SHIPPING_RATE_CARD_VERSION_CONFLICT
            );
        }

        rateCard.rename(request.name());

        rateCard.clearConfiguration();
        rateCardRepository.flush();

        rateCard.replaceConfiguration(
                request.baseDistanceMeters(),
                request.baseFee(),
                mapper.toDistanceTiers(request),
                mapper.toGoodsSurcharges(request),
                mapper.toWeightSurcharges(request)
        );

        rateCardRepository.flush();

        log.info(
                "Shipping rate card updated rateCardId={} adminId={}",
                rateCardId,
                adminId
        );

        return mapper.toDetailResponse(rateCard);
    }

    @Override
    @Transactional
    public ShippingRateCardDetailResponse activateRateCard(
            Long rateCardId,
            Long adminId
    ) {
        validateRateCardId(rateCardId);
        validateAdminId(adminId);

        DeliveryServiceType serviceType = rateCardRepository
                .findServiceTypeById(rateCardId)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        ErrorCode.SHIPPING_RATE_CARD_NOT_FOUND
                ));

        ShippingPricingConfiguration configuration =
                getConfigurationForUpdate(serviceType);

        ShippingRateCard target =
                rateCardRepository.findByIdForUpdate(rateCardId)
                        .orElseThrow(() -> new BusinessException(
                                HttpStatus.NOT_FOUND,
                                ErrorCode.SHIPPING_RATE_CARD_NOT_FOUND
                        ));

        if (target.isNotDraft()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.SHIPPING_RATE_CARD_STATUS_INVALID,
                    target.getStatus()
            );
        }

        if (!validator.isValidForActivation(target)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.SHIPPING_RATE_CARD_CONFIGURATION_INVALID
            );
        }

        Instant now = Instant.now();
        ShippingRateCard current =
                configuration.getActiveRateCard();

        if (current != null) {
            ShippingRateCard lockedCurrent =
                    rateCardRepository.findByIdForUpdate(current.getId())
                            .orElseThrow(() -> new IllegalStateException(
                                    "Active shipping rate card referenced by configuration is missing"
                            ));

            lockedCurrent.retire(now);
        }

        target.activate(now);
        configuration.changeActiveRateCard(target);

        rateCardRepository.flush();
        configurationRepository.flush();

        log.info(
                "Shipping rate card activated rateCardId={} version={} adminId={}",
                target.getId(),
                target.getVersionNumber(),
                adminId
        );

        return mapper.toDetailResponse(target);
    }

    private void validateConfiguration(
            SaveShippingRateCardRequest request
    ) {
        if (!validator.isValid(request)) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.SHIPPING_RATE_CARD_CONFIGURATION_INVALID
            );
        }
    }

    private void validatePagination(int page, int size) {
        if (page < 0
                || size < 1
                || size > BaseConstant.SHIPPING_RATE_CARD_MAX_PAGE_SIZE) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void validateRateCardId(Long rateCardId) {
        if (rateCardId == null || rateCardId <= 0) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    private void validateAdminId(Long adminId) {
        if (adminId == null || adminId <= 0) {
            throw new IllegalArgumentException(
                    "Admin ID must be greater than zero"
            );
        }
    }

    private Page<ShippingRateCard> findRateCards(
            DeliveryServiceType serviceType,
            ShippingRateCardStatus status,
            PageRequest pageRequest
    ) {
        if (serviceType == null) {
            return status == null
                    ? rateCardRepository.findAll(pageRequest)
                    : rateCardRepository.findByStatus(status, pageRequest);
        }

        return status == null
                ? rateCardRepository.findByServiceType(
                serviceType,
                pageRequest
        )
                : rateCardRepository.findByServiceTypeAndStatus(
                serviceType,
                status,
                pageRequest
        );
    }

    private ShippingPricingConfiguration getConfigurationForUpdate(
            DeliveryServiceType serviceType
    ) {
        return configurationRepository
                .findByServiceTypeForUpdate(serviceType)
                .orElseThrow(() -> new IllegalStateException(
                        "Shipping pricing configuration is missing for "
                                + serviceType
                ));
    }

}