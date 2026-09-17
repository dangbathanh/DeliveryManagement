package com.project.order_and_delivery_management.assignment.internal.service;

import com.project.order_and_delivery_management.assignment.internal.mapper.DeliveryProofMapper;
import com.project.order_and_delivery_management.core.constant.BaseConstant;
import com.project.order_and_delivery_management.core.constant.DeliveryProofType;
import com.project.order_and_delivery_management.core.constant.ErrorCode;
import com.project.order_and_delivery_management.core.exception.BusinessException;
import com.project.order_and_delivery_management.core.exception.ImageValidationException;
import com.project.order_and_delivery_management.core.model.ProcessedImage;
import com.project.order_and_delivery_management.core.service.ImageProcessingService;
import com.project.order_and_delivery_management.core.service.ObjectStorageService;
import com.project.order_and_delivery_management.assignment.internal.model.AttachDeliveryProofCommand;
import com.project.order_and_delivery_management.assignment.internal.model.StagedDeliveryProofImage;
import com.project.order_and_delivery_management.assignment.internal.model.DeliveryProofSnapshot;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryProof;
import com.project.order_and_delivery_management.assignment.internal.repository.DeliveryProofRepository;
import com.project.order_and_delivery_management.assignment.internal.util.DeliveryProofStorageKeyFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryProofService {

    private final DeliveryProofRepository proofRepository;
    private final ImageProcessingService imageProcessingService;
    private final ObjectStorageService objectStorageService;
    private final DeliveryProofMapper proofMapper;

    @Transactional(propagation = Propagation.NEVER)
    public List<StagedDeliveryProofImage> stage(
            Long assignmentId,
            DeliveryProofType proofType,
            List<MultipartFile> files
    ) {
        validateIdentity(assignmentId, proofType);
        validateImageCount(files);

        List<StagedDeliveryProofImage> staged =
                new ArrayList<>(files.size());

        try {
            for (int sequence = 0;
                 sequence < files.size();
                 sequence++) {
                ProcessedImage image = process(files.get(sequence));

                String tempKey =
                        DeliveryProofStorageKeyFactory.createTemp(
                                image.format()
                        );

                String finalKey =
                        DeliveryProofStorageKeyFactory.createFinal(
                                assignmentId,
                                proofType,
                                image.format()
                        );

                StagedDeliveryProofImage stagedImage =
                        new StagedDeliveryProofImage(
                                sequence,
                                tempKey,
                                finalKey,
                                image.format().getContentType(),
                                image.contentLength()
                        );

                staged.add(stagedImage);

                try (ByteArrayInputStream input =
                             new ByteArrayInputStream(
                                     image.content()
                             )) {
                    objectStorageService.upload(
                            tempKey,
                            input,
                            image.contentLength(),
                            image.format().getContentType()
                    );
                }
            }

            return List.copyOf(staged);
        } catch (RuntimeException exception) {
            cleanup(staged);
            throw exception;
        } catch (IOException exception) {
            cleanup(staged);
            throw new IllegalStateException(
                    "Cannot close processed proof image",
                    exception
            );
        }
    }

    @Transactional(propagation = Propagation.NEVER)
    public void promote(List<StagedDeliveryProofImage> images) {
        validateStagedImages(images);

        try {
            for (StagedDeliveryProofImage image : images) {
                objectStorageService.move(
                        image.tempObjectKey(),
                        image.finalObjectKey());
            }
        } catch (RuntimeException exception) {
            cleanup(images);
            throw exception;
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<DeliveryProofSnapshot> attach(
            AttachDeliveryProofCommand command
    ) {
        validateCommand(command);

        if (proofRepository.existsByAssignmentIdAndProofType(
                command.assignmentId(),
                command.proofType()
        )) {
            throw new BusinessException(
                    HttpStatus.CONFLICT,
                    ErrorCode.DELIVERY_PROOF_ALREADY_EXISTS
            );
        }

        List<DeliveryProof> proofs =
                new ArrayList<>(command.images().size());

        for (StagedDeliveryProofImage image : command.images()) {
            proofs.add(DeliveryProof.create(
                    command.orderId(),
                    command.assignmentId(),
                    command.shipperId(),
                    command.proofType(),
                    image.sequence(),
                    image.finalObjectKey(),
                    image.contentType(),
                    image.sizeBytes(),
                    command.recordedAt()
            ));
        }

        return proofRepository.saveAllAndFlush(proofs)
                .stream()
                .map(proofMapper::toSnapshot)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DeliveryProofSnapshot> findByAssignment(
            Long assignmentId,
            DeliveryProofType proofType
    ) {
        validateIdentity(assignmentId, proofType);

        return proofRepository
                .findByAssignmentIdAndProofTypeOrderBySequenceAsc(
                        assignmentId,
                        proofType
                )
                .stream()
                .map(proofMapper::toSnapshot)
                .toList();
    }

    public void cleanup(
            List<StagedDeliveryProofImage> images
    ) {
        if (images == null) {
            return;
        }

        for (StagedDeliveryProofImage image : images) {
            cleanupObject(image.tempObjectKey());
            cleanupObject(image.finalObjectKey());
        }
    }

    private ProcessedImage process(MultipartFile file) {
        try {
            return imageProcessingService.process(
                    file,
                    BaseConstant.DELIVERY_PROOF_IMAGE_MAX_SIZE_BYTES
            );
        } catch (ImageValidationException exception) {
            throw new BusinessException(
                    switch (exception.getFailure()) {
                        case REQUIRED ->
                                ErrorCode.DELIVERY_PROOF_IMAGE_REQUIRED;
                        case SIZE_EXCEEDED ->
                                ErrorCode.DELIVERY_PROOF_IMAGE_SIZE_EXCEEDED;
                        case FORMAT_UNSUPPORTED ->
                                ErrorCode.DELIVERY_PROOF_IMAGE_FORMAT_UNSUPPORTED;
                        case INVALID ->
                                ErrorCode.DELIVERY_PROOF_IMAGE_INVALID;
                    }
            );
        }
    }

    private void validateImageCount(
            List<MultipartFile> files
    ) {
        if (files == null
                || files.isEmpty()
                || files.size()
                > BaseConstant.DELIVERY_PROOF_MAX_IMAGE_COUNT) {
            throw new BusinessException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.DELIVERY_PROOF_IMAGE_COUNT_INVALID,
                    BaseConstant.DELIVERY_PROOF_MIN_IMAGE_COUNT,
                    BaseConstant.DELIVERY_PROOF_MAX_IMAGE_COUNT
            );
        }
    }

    private void validateCommand(
            AttachDeliveryProofCommand command
    ) {
        if (command == null
                || command.orderId() == null
                || command.orderId() <= 0
                || command.shipperId() == null
                || command.shipperId() <= 0
                || command.recordedAt() == null) {
            throw new IllegalArgumentException(
                    "Attach Delivery proof command is invalid"
            );
        }

        validateIdentity(
                command.assignmentId(),
                command.proofType()
        );

        validateStagedImages(command.images());
    }

    private void validateStagedImages(
            List<StagedDeliveryProofImage> images
    ) {
        if (images == null
                || images.isEmpty()
                || images.size()
                > BaseConstant.DELIVERY_PROOF_MAX_IMAGE_COUNT) {
            throw new IllegalArgumentException(
                    "Staged Delivery proof image count is invalid"
            );
        }

        for (int index = 0; index < images.size(); index++) {
            StagedDeliveryProofImage image = images.get(index);

            if (image == null
                    || image.sequence() != index
                    || image.tempObjectKey() == null
                    || image.tempObjectKey().isBlank()
                    || image.finalObjectKey() == null
                    || image.finalObjectKey().isBlank()
                    || image.contentType() == null
                    || image.contentType().isBlank()
                    || image.sizeBytes() <= 0) {
                throw new IllegalArgumentException(
                        "Staged Delivery proof metadata is invalid"
                );
            }
        }
    }

    private void validateIdentity(
            Long assignmentId,
            DeliveryProofType proofType
    ) {
        if (assignmentId == null || assignmentId <= 0) {
            throw new IllegalArgumentException(
                    "Assignment ID must be greater than zero"
            );
        }

        if (proofType == null) {
            throw new IllegalArgumentException(
                    "Delivery proof type is required"
            );
        }
    }

    private void cleanupObject(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            return;
        }

        try {
            objectStorageService.delete(objectKey);
        } catch (RuntimeException cleanupException) {
            log.warn(
                    "Delivery proof cleanup failed objectPhase=compensation",
                    cleanupException
            );
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public List<DeliveryProofSnapshot> requireRecorded(
            Long orderId,
            Long assignmentId,
            Long shipperId,
            DeliveryProofType proofType,
            Instant recordedAt
    ) {
        List<DeliveryProofSnapshot> proofs = findByAssignment(assignmentId, proofType);

        if (proofs.isEmpty()
                || proofs.size() > BaseConstant.DELIVERY_PROOF_MAX_IMAGE_COUNT) {
            throw new IllegalStateException("Recorded delivery proof set is incomplete");
        }

        if (recordedAt == null) {
            throw new IllegalStateException("Recorded proof lifecycle time is missing");
        }

        for (int index = 0; index < proofs.size(); index++) {
            DeliveryProofSnapshot proof = proofs.get(index);

            boolean identityMatches = Objects.equals(proof.orderId(), orderId)
                    && Objects.equals(proof.assignmentId(), assignmentId)
                    && Objects.equals(proof.shipperId(), shipperId);

            if (!identityMatches || proof.proofType() != proofType) {
                throw new IllegalStateException("Recorded proof identity does not match");
            }

            if (proof.sequence() != index
                    || !recordedAt.equals(proof.recordedAt())) {
                throw new IllegalStateException("Recorded proof metadata is inconsistent");
            }
        }

        return proofs;
    }

}