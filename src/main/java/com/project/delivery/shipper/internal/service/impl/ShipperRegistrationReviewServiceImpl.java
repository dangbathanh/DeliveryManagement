package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.constant.ErrorCode;
import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.service.ObjectStorageService;
import com.project.delivery.shipper.api.dto.request.RejectShipperRegistrationRequest;
import com.project.delivery.shipper.api.dto.response.ShipperRegistrationDetailResponse;
import com.project.delivery.shipper.api.dto.response.ShipperRegistrationReviewResponse;
import com.project.delivery.shipper.api.dto.response.ShipperRegistrationSummaryResponse;
import com.project.delivery.shipper.api.service.ShipperRegistrationReviewService;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.entity.ShipperRegistration;
import com.project.delivery.shipper.internal.mapper.ShipperRegistrationMapper;
import com.project.delivery.shipper.internal.repository.ShipperRegistrationRepository;
import com.project.delivery.wallet.api.service.ShipperWalletProvisioningService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.project.delivery.shipper.internal.constant.ShipperConstant.SHIPPER_PROFILE_PRESIGNED_GET_TTL;
import static com.project.delivery.shipper.internal.constant.ShipperConstant.SHIPPER_REGISTRATION_MAX_PAGE_SIZE;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShipperRegistrationReviewServiceImpl
        implements ShipperRegistrationReviewService {

    private final ShipperRegistrationRepository registrationRepository;
    private final ShipperRegistrationMapper registrationMapper;
    private final ObjectStorageService objectStorageService;
    private final ShipperWalletProvisioningService
            walletProvisioningService;

    @Override
    @Transactional(readOnly = true)
    public PagedData<ShipperRegistrationSummaryResponse> getRegistrations(
            ShipperRegistrationStatus status,
            int page,
            int size
    ) {
        validatePagination(status, page, size);

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.asc("createdAt"),
                        Sort.Order.asc("id")
                )
        );

        Page<ShipperRegistration> registrations =
                registrationRepository.findByStatus(status, pageRequest);

        return PagedData.<ShipperRegistrationSummaryResponse>builder()
                .page(registrations.getNumber())
                .size(registrations.getSize())
                .totalElements(registrations.getTotalElements())
                .totalPages(registrations.getTotalPages())
                .content(registrations.getContent()
                        .stream()
                        .map(registrationMapper::toSummaryResponse)
                        .toList())
                .build();
    }

    private void validatePagination(
            ShipperRegistrationStatus status,
            int page,
            int size
    ) {
        if (status == null
                || page < 0
                || size < 1
                || size > SHIPPER_REGISTRATION_MAX_PAGE_SIZE) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.VALIDATE_ERROR
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ShipperRegistrationDetailResponse getRegistrationDetail(
            Long registrationId
    ) {
        ShipperRegistration registration =
                registrationRepository.findDetailById(registrationId)
                        .orElseThrow(this::registrationNotFound);

        String identityImageFrontUrl = createPresignedUrl(
                registration.getIdentityImageFrontUrl()
        );

        String identityImageBackUrl = createPresignedUrl(
                registration.getIdentityImageBackUrl()
        );

        String driverLicenseFrontUrl = createPresignedUrl(
                registration.getDriverLicenseFrontUrl()
        );

        String vehicleRegistrationUrl = createPresignedUrl(
                registration.getVehicleRegistrationUrl()
        );

        return registrationMapper.toDetailResponse(
                registration,
                identityImageFrontUrl,
                identityImageBackUrl,
                driverLicenseFrontUrl,
                vehicleRegistrationUrl
        );
    }

    private String createPresignedUrl(String objectKey) {
        return objectStorageService.createPresignedGetUrl(
                objectKey,
                SHIPPER_PROFILE_PRESIGNED_GET_TTL
        ).url();
    }

    private BusinessException registrationNotFound() {
        return new BusinessException(
                HttpStatus.NOT_FOUND,
                ShipperErrorCode.REGISTRATION_NOT_FOUND
        );
    }
    @Override
    @Transactional
    public ShipperRegistrationReviewResponse approve(
            Long registrationId,
            Long adminId
    ) {
        ShipperRegistration registration =
                registrationRepository.findForReviewById(registrationId)
                        .orElseThrow(this::registrationNotFound);

        if (!registration.approve()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ShipperErrorCode.REGISTRATION_STATUS_INVALID,
                    registration.getStatus()
            );
        }

        Shipper shipper = registration.getShipper();

        if (!shipper.approveOnboarding(registration)) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ShipperErrorCode.ONBOARDING_STATUS_INVALID,
                    shipper.getAccessStatus(),
                    shipper.getOnboardingStatus()
            );
        }

        walletProvisioningService.provision(shipper.getId());

        log.info(
                "Shipper registration approved. registrationId={}, shipperId={}, adminId={}",
                registration.getId(),
                shipper.getId(),
                adminId
        );

        return registrationMapper.toReviewResponse(registration);
    }
    @Override
    @Transactional
    public ShipperRegistrationReviewResponse reject(
            Long registrationId,
            Long adminId,
            RejectShipperRegistrationRequest request
    ) {
        ShipperRegistration registration =
                registrationRepository.findForReviewById(registrationId)
                        .orElseThrow(this::registrationNotFound);

        if (!registration.reject(request.rejectionReason())) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ShipperErrorCode.REGISTRATION_STATUS_INVALID,
                    registration.getStatus()
            );
        }

        Shipper shipper = registration.getShipper();

        if (!shipper.rejectOnboarding()) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ShipperErrorCode.ONBOARDING_STATUS_INVALID,
                    shipper.getAccessStatus(),
                    shipper.getOnboardingStatus()
            );
        }

        log.info(
                "Shipper registration rejected. registrationId={}, shipperId={}, adminId={}",
                registration.getId(),
                shipper.getId(),
                adminId
        );

        return registrationMapper.toReviewResponse(registration);
    }


}
