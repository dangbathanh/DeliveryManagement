package com.project.delivery.assignment.internal.controller;

import com.project.delivery.assignment.api.dto.request.CancelShipperAssignmentRequest;
import com.project.delivery.assignment.api.dto.request.FailDeliveryRequest;
import com.project.delivery.assignment.api.dto.response.*;
import com.project.delivery.assignment.api.service.ShipperAssignmentHistoryService;
import com.project.delivery.assignment.api.service.ShipperAssignmentService;
import com.project.delivery.core.config.OpenAPIConfig;
import com.project.delivery.core.constant.DeliveryAssignmentStatus;
import com.project.delivery.core.model.ApiResponse;
import com.project.delivery.core.model.PagedData;
import com.project.delivery.core.security.AppPrincipal;
import com.project.delivery.core.util.ResponseUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/shipper/assignments")
@RequiredArgsConstructor
@Tag(
        name = "Shipper Assignment",
        description = "API thực hiện và tra cứu Assignment của Shipper"
)
@SecurityRequirement(name = OpenAPIConfig.SECURITY_SCHEME_NAME)
@PreAuthorize("hasAuthority('ACCOUNT_SHIPPER')")
public class ShipperAssignmentController {

    private final ShipperAssignmentService assignmentService;
    private final ShipperAssignmentHistoryService historyService;

    @GetMapping("/history")
    @Operation(summary = "Shipper xem lịch sử Assignment đã kết thúc")
    public ResponseEntity<ApiResponse<
            PagedData<ShipperAssignmentHistorySummaryResponse>>> getHistory(
            @AuthenticationPrincipal AppPrincipal principal,
            @RequestParam(required = false)
            DeliveryAssignmentStatus status,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant endedFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant endedTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseUtils.success(
                historyService.getHistory(
                        principal.subjectId(),
                        status,
                        endedFrom,
                        endedTo,
                        page,
                        size
                )
        );
    }

    @GetMapping("/history/{assignmentId}")
    @Operation(summary = "Shipper xem chi tiết Assignment đã kết thúc")
    public ResponseEntity<ApiResponse<
            ShipperAssignmentHistoryDetailResponse>> getHistoryDetail(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId
    ) {
        return ResponseUtils.success(
                historyService.getHistoryDetail(
                        principal.subjectId(),
                        assignmentId
                )
        );
    }

    @GetMapping("/current")
    @Operation(summary = "Shipper xem Assignment hiện tại")
    public ResponseEntity<ApiResponse<ShipperAssignmentResponse>>
    getCurrentAssignment(
            @AuthenticationPrincipal AppPrincipal principal
    ) {
        return ResponseUtils.success(
                assignmentService.getCurrentAssignment(
                        principal.subjectId()
                )
        );
    }

    @PostMapping("/{assignmentId}/cancel")
    @Operation(summary = "Shipper hủy Assignment trước khi lấy hàng")
    public ResponseEntity<ApiResponse<
            ShipperAssignmentCancellationResponse>> cancelAssignment(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId,
            @Valid @RequestBody(required = false)
            CancelShipperAssignmentRequest request
    ) {
        return ResponseUtils.success(
                assignmentService.cancelAssignment(
                        principal.subjectId(),
                        assignmentId,
                        request == null ? null : request.reason()
                )
        );
    }

    @PostMapping("/{assignmentId}/arrive-pickup")
    @Operation(summary = "Shipper báo đã đến điểm lấy hàng")
    public ResponseEntity<ApiResponse<ShipperArrivalResponse>> arriveAtPickup(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId
    ) {
        return ResponseUtils.success(
                assignmentService.arriveAtPickup(
                        principal.subjectId(),
                        assignmentId
                )
        );
    }

    @PostMapping(
            path = "/{assignmentId}/pickup",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @Operation(
            summary = "Shipper xác nhận đã lấy hàng, ứng tiền hàng và thu phí Sender"
    )
    public ResponseEntity<ApiResponse<ShipperPickupResponse>>
    confirmPickup(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId,
            @RequestPart("proofImages")
            List<MultipartFile> proofImages
    ) {
        return ResponseUtils.success(
                assignmentService.confirmPickup(
                        principal.subjectId(),
                        assignmentId,
                        proofImages
                )
        );
    }

    @PostMapping("/{assignmentId}/start-delivery")
    @Operation(summary = "Shipper bắt đầu giao hàng tới Receiver")
    public ResponseEntity<ApiResponse<ShipperDeliveryStartResponse>>
    startDelivery(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId
    ) {
        return ResponseUtils.success(
                assignmentService.startDelivery(
                        principal.subjectId(),
                        assignmentId
                )
        );
    }

    @PostMapping("/{assignmentId}/arrive-delivery")
    @Operation(summary = "Shipper báo đã đến điểm giao hàng")
    public ResponseEntity<ApiResponse<ShipperArrivalResponse>> arriveAtDelivery(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId
    ) {
        return ResponseUtils.success(
                assignmentService.arriveAtDelivery(
                        principal.subjectId(),
                        assignmentId
                )
        );
    }

    @PostMapping(
            path = "/{assignmentId}/complete-delivery",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @Operation(summary = "Shipper xác nhận giao hàng thành công")
    public ResponseEntity<ApiResponse<ShipperDeliveryCompletionResponse>>
    completeDelivery(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId,
            @RequestPart("proofImages")
            List<MultipartFile> proofImages
    ) {
        return ResponseUtils.success(
                assignmentService.completeDelivery(
                        principal.subjectId(),
                        assignmentId,
                        proofImages
                )
        );
    }

    @PostMapping(
            path = "/{assignmentId}/fail-delivery",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @Operation(summary = "Shipper báo giao thất bại và chuyển hoàn về Sender")
    public ResponseEntity<ApiResponse<ShipperReturnResponse>> failDelivery(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId,
            @Valid @RequestPart("request") FailDeliveryRequest request,
            @RequestPart("proofImages") List<MultipartFile> proofImages
    ) {
        return ResponseUtils.success(
                assignmentService.failDelivery(
                        principal.subjectId(),
                        assignmentId,
                        request,
                        proofImages));
    }

    @PostMapping(
            path = "/{assignmentId}/complete-return",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @Operation(summary = "Shipper xác nhận đã nhận đủ tiền và bàn giao hàng hoàn cho Sender")
    public ResponseEntity<ApiResponse<ShipperReturnResponse>> completeReturn(
            @AuthenticationPrincipal AppPrincipal principal,
            @PathVariable Long assignmentId,
            @RequestPart("proofImages") List<MultipartFile> proofImages
    ) {
        return ResponseUtils.success(
                assignmentService.completeReturn(
                        principal.subjectId(),
                        assignmentId,
                        proofImages));
    }

}
