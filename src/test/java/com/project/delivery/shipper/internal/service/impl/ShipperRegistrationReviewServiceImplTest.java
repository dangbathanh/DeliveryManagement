package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.exception.BusinessException;
import com.project.delivery.core.service.ObjectStorageService;
import com.project.delivery.shipper.api.dto.request.RejectShipperRegistrationRequest;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.shipper.internal.constant.ShipperErrorCode;
import com.project.delivery.shipper.internal.entity.Shipper;
import com.project.delivery.shipper.internal.entity.ShipperRegistration;
import com.project.delivery.shipper.internal.mapper.ShipperRegistrationMapper;
import com.project.delivery.shipper.internal.repository.ShipperRegistrationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShipperRegistrationReviewServiceImplTest {
    private static final long REGISTRATION_ID = 10L;
    private static final long ADMIN_ID = 20L;
    private static final String REASON = "Please upload a clearer photo";

    @Mock private ShipperRegistrationRepository registrations;
    @Mock private ShipperRegistrationMapper mapper;
    @Mock private ObjectStorageService storage;
    @InjectMocks private ShipperRegistrationReviewServiceImpl service;

    @Test
    void approveCopiesProfileAndKeepsSourceRegistration() {
        ShipperRegistration registration = registrationWith(ShipperRegistrationStatus.PENDING);

        service.approve(REGISTRATION_ID, ADMIN_ID);

        Shipper shipper = registration.getShipper();
        assertEquals(ShipperRegistrationStatus.APPROVED, registration.getStatus());
        assertEquals(ShipperOnboardingStatus.APPROVED, shipper.getOnboardingStatus());
        assertSame(registration, shipper.getApprovedFromRegistration());
        assertEquals(registration.getFullName(), shipper.getFullName());
        assertEquals(registration.getIdentityImageFrontUrl(), shipper.getIdentityImageFrontUrl());
    }

    @Test
    void rejectKeepsReasonAndLetsShipperSubmitAgain() {
        ShipperRegistration registration = registrationWith(ShipperRegistrationStatus.PENDING);

        service.reject(REGISTRATION_ID, ADMIN_ID, new RejectShipperRegistrationRequest(REASON));

        assertEquals(ShipperRegistrationStatus.REJECTED, registration.getStatus());
        assertEquals(REASON, registration.getRejectionReason());
        assertEquals(ShipperOnboardingStatus.PENDING_PROFILE, registration.getShipper().getOnboardingStatus());
    }

    @Test
    void alreadyReviewedRegistrationCannotBeApproved() {
        ShipperRegistration registration = registrationWith(ShipperRegistrationStatus.REJECTED);

        var error = assertThrows(BusinessException.class, () -> service.approve(REGISTRATION_ID, ADMIN_ID));

        assertEquals(ShipperErrorCode.REGISTRATION_STATUS_INVALID, error.getCode());
        assertEquals(ShipperRegistrationStatus.REJECTED, registration.getStatus());
        verifyNoInteractions(mapper, storage);
    }

    private ShipperRegistration registrationWith(ShipperRegistrationStatus status) {
        Shipper shipper = Shipper.builder()
                .accessStatus(ShipperAccessStatus.ACTIVE)
                .onboardingStatus(ShipperOnboardingStatus.PENDING_APPROVAL)
                .build();
        ReflectionTestUtils.setField(shipper, "id", 30L);
        ShipperRegistration registration = ShipperRegistration.builder()
                .shipper(shipper)
                .fullName("Test Shipper")
                .identityImageFrontUrl("shipper-profile/images/identity-front.png")
                .status(status)
                .build();
        when(registrations.findForReviewById(REGISTRATION_ID)).thenReturn(Optional.of(registration));
        return registration;
    }
}
