package com.project.order_and_delivery_management.assignment.api.service;

import com.project.order_and_delivery_management.assignment.api.dto.request.FailDeliveryRequest;
import com.project.order_and_delivery_management.assignment.api.dto.response.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ShipperAssignmentService {

    ShipperAssignmentResponse getCurrentAssignment(
            Long shipperId
    );

    ShipperAssignmentCancellationResponse cancelAssignment(
            Long shipperId,
            Long assignmentId,
            String reason
    );

    ShipperPickupResponse confirmPickup(
            Long shipperId,
            Long assignmentId,
            List<MultipartFile> proofImages
    );

    ShipperReceiverCollectionResponse confirmReceiverCollection(
            Long shipperId,
            Long assignmentId
    );

    ShipperDeliveryStartResponse startDelivery(
            Long shipperId,
            Long assignmentId
    );

    ShipperDeliveryCompletionResponse completeDelivery(
            Long shipperId,
            Long assignmentId,
            List<MultipartFile> proofImages
    );

    ShipperReturnResponse failDelivery(
            Long shipperId,
            Long assignmentId,
            FailDeliveryRequest request,
            List<MultipartFile> proofImages
    );

    ShipperReturnResponse completeReturn(
            Long shipperId,
            Long assignmentId,
            List<MultipartFile> proofImages
    );

}