package com.project.delivery.shipper.internal.service.impl;

import com.project.delivery.core.constant.SupportedImageFormat;
import com.project.delivery.core.model.ProcessedImage;
import com.project.delivery.core.service.ObjectStorageService;
import com.project.delivery.shipper.api.dto.request.SubmitShipperRegistrationFiles;
import com.project.delivery.shipper.api.dto.request.SubmitShipperRegistrationRequest;
import com.project.delivery.shipper.api.dto.response.ShipperOnboardingStatusResponse;
import com.project.delivery.shipper.api.model.ShipperAccessStatus;
import com.project.delivery.shipper.api.model.ShipperOnboardingStatus;
import com.project.delivery.shipper.api.model.ShipperRegistrationStatus;
import com.project.delivery.shipper.internal.mapper.ShipperOnboardingMapper;
import com.project.delivery.shipper.internal.repository.ShipperRegistrationRepository;
import com.project.delivery.shipper.internal.repository.ShipperRepository;
import com.project.delivery.shipper.internal.service.ShipperOnboardingTransactionalService;
import com.project.delivery.shipper.internal.service.ShipperProfileImageValidator;
import com.project.delivery.shipper.internal.util.ShipperProfileStorageKeyFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShipperOnboardingServiceImplTest {
    private static final long SHIPPER_ID = 1L;
    private static final SubmitShipperRegistrationRequest REQUEST =
            new SubmitShipperRegistrationRequest("Test Shipper", "MOTORBIKE", "TEST-01", "LICENSE-01");

    @Mock private ShipperRepository shippers;
    @Mock private ShipperRegistrationRepository registrations;
    @Mock private ShipperOnboardingMapper mapper;
    @Mock private ShipperProfileImageValidator validator;
    @Mock private ObjectStorageService storage;
    @Mock private ShipperOnboardingTransactionalService transactionalService;
    @InjectMocks private ShipperOnboardingServiceImpl service;

    private SubmitShipperRegistrationFiles files;

    @BeforeEach
    void setUp() {
        byte[] content = {1, 2, 3};
        var image = new MockMultipartFile("image", content);
        files = new SubmitShipperRegistrationFiles(image, image, image, image);
        when(validator.validate(same(image), any())).thenReturn(new ProcessedImage(content, SupportedImageFormat.PNG));
    }

    @Test
    void uploadsFourTempObjectsBeforeCallingTransactionalSubmit() {
        var response = new ShipperOnboardingStatusResponse(2L, ShipperRegistrationStatus.PENDING,
                ShipperAccessStatus.ACTIVE, ShipperOnboardingStatus.PENDING_APPROVAL, null, Instant.now());
        when(transactionalService.submit(eq(SHIPPER_ID), same(REQUEST), anyMap())).thenReturn(response);

        assertSame(response, service.submit(SHIPPER_ID, REQUEST, files));

        var ordered = inOrder(storage, transactionalService);
        ordered.verify(storage, times(4)).upload(startsWith("temp/"), any(), eq(3L), eq("image/png"));
        ordered.verify(transactionalService).submit(eq(SHIPPER_ID), same(REQUEST), argThat(keys -> keys.size() == 4));
        verify(storage, never()).delete(anyString());
    }

    @Test
    void transactionalFailureCleansUpTempAndFinalKeysWithoutMaskingTheError() {
        // The current flow moves MinIO objects while holding a DB lock, which is not optimal.
        // A future transactional outbox can move that work to an event worker after commit.
        var failure = new IllegalStateException("transaction failed");
        when(transactionalService.submit(eq(SHIPPER_ID), same(REQUEST), anyMap())).thenThrow(failure);
        doThrow(new IllegalStateException("cleanup failed")).doNothing().when(storage).delete(anyString());

        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.submit(SHIPPER_ID, REQUEST, files)));

        var uploaded = ArgumentCaptor.forClass(String.class);
        verify(storage, times(4)).upload(uploaded.capture(), any(), eq(3L), eq("image/png"));
        for (String key : uploaded.getAllValues()) {
            verify(storage).delete(key);
            verify(storage).delete(ShipperProfileStorageKeyFactory.toFinal(key));
        }
    }

    @Test
    void failedUploadCleansUpTrackedKeysAndSkipsTransactionalSubmit() {
        var failure = new IllegalStateException("upload failed");
        doNothing().doThrow(failure).when(storage).upload(anyString(), any(), anyLong(), anyString());

        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.submit(SHIPPER_ID, REQUEST, files)));

        var uploaded = ArgumentCaptor.forClass(String.class);
        verify(storage, times(2)).upload(uploaded.capture(), any(), anyLong(), anyString());
        for (String key : uploaded.getAllValues()) {
            verify(storage).delete(key);
            verify(storage).delete(ShipperProfileStorageKeyFactory.toFinal(key));
        }
        verifyNoInteractions(transactionalService);
    }
}
