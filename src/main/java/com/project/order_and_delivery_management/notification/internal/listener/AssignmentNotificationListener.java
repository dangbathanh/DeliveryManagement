package com.project.order_and_delivery_management.notification.internal.listener;

import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentCancelledEvent;
import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentCreatedEvent;
import com.project.order_and_delivery_management.assignment.api.event.DeliveryOfferCreatedEvent;
import com.project.order_and_delivery_management.assignment.api.event.OrderMatchingExhaustedEvent;
import com.project.order_and_delivery_management.assignment.api.event.OrderMatchingRetriedEvent;
import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentCancelledBy;
import com.project.order_and_delivery_management.core.constant.PushNotificationType;
import com.project.order_and_delivery_management.notification.internal.model.PushNotificationCommand;
import com.project.order_and_delivery_management.notification.internal.service.FirebasePushNotificationSender;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class AssignmentNotificationListener {

    private final FirebasePushNotificationSender pushSender;

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleOfferCreated(
            DeliveryOfferCreatedEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        "Có đề xuất giao hàng mới",
                        "Bạn có đề xuất giao đơn "
                                + event.orderCode()
                                + ". Hãy phản hồi trước khi hết hạn.",
                        Map.of(
                                "type",
                                PushNotificationType
                                        .DELIVERY_OFFER_CREATED
                                        .name(),
                                "orderId",
                                event.orderId().toString(),
                                "orderCode",
                                event.orderCode(),
                                "offerId",
                                event.offerId().toString(),
                                "expiresAt",
                                event.expiresAt().toString()
                        )
                );

        pushSender.send(
                AuthDomain.SHIPPER,
                event.shipperId(),
                command
        );
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAssignmentCreated(
            DeliveryAssignmentCreatedEvent event
    ) {
        Map<String, String> data = new HashMap<>();

        data.put(
                "type",
                PushNotificationType
                        .DELIVERY_ASSIGNMENT_CREATED
                        .name()
        );
        data.put("orderId", event.orderId().toString());
        data.put("orderCode", event.orderCode());
        data.put(
                "assignmentId",
                event.assignmentId().toString()
        );

        if (event.offerId() != null) {
            data.put("offerId", event.offerId().toString());
        }

        PushNotificationCommand command =
                new PushNotificationCommand(
                        event.offerId() == null
                                ? "Bạn được phân công đơn giao hàng"
                                : "Nhận đơn thành công",
                        "Bạn được phân công giao đơn "
                                + event.orderCode() + ".",
                        data
                );

        pushSender.send(
                AuthDomain.SHIPPER,
                event.shipperId(),
                command
        );
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleMatchingExhausted(
            OrderMatchingExhaustedEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        "Chưa tìm thấy Shipper",
                        "Đơn " + event.orderCode()
                                + " chưa tìm được Shipper. "
                                + "Bạn có thể thử tìm lại hoặc hủy đơn.",
                        Map.of(
                                "type",
                                PushNotificationType
                                        .ORDER_MATCHING_EXHAUSTED
                                        .name(),
                                "matchingId",
                                event.matchingId().toString(),
                                "orderId",
                                event.orderId().toString(),
                                "orderCode",
                                event.orderCode()
                        )
                );

        sendToCustomers(
                event.customerId(),
                event.receiverCustomerId(),
                command
        );
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleMatchingRetried(
            OrderMatchingRetriedEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        "Đang tìm lại Shipper",
                        "Hệ thống đang tìm lại Shipper cho đơn "
                                + event.orderCode() + ".",
                        Map.of(
                                "type",
                                PushNotificationType
                                        .ORDER_MATCHING_RETRIED
                                        .name(),
                                "matchingId",
                                event.matchingId().toString(),
                                "orderId",
                                event.orderId().toString(),
                                "orderCode",
                                event.orderCode()
                        )
                );

        sendToCustomers(
                event.customerId(),
                event.receiverCustomerId(),
                command
        );
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAssignmentCancelled(
            DeliveryAssignmentCancelledEvent event
    ) {

        if (event.cancelledBy()
                == DeliveryAssignmentCancelledBy.ADMIN) {
            PushNotificationCommand command =
                    new PushNotificationCommand(
                            "Phân công đã được thay đổi",
                            "Admin đã điều phối lại đơn "
                                    + event.orderCode() + ".",
                            Map.of(
                                    "type",
                                    PushNotificationType
                                            .DELIVERY_ASSIGNMENT_CANCELLED
                                            .name(),
                                    "assignmentId",
                                    event.assignmentId().toString(),
                                    "orderId",
                                    event.orderId().toString(),
                                    "orderCode",
                                    event.orderCode()
                            )
                    );

            pushSender.send(
                    AuthDomain.SHIPPER,
                    event.shipperId(),
                    command
            );

            return;
        }

        PushNotificationCommand command =
                new PushNotificationCommand(
                        "Shipper đã hủy nhận đơn",
                        "Shipper đã hủy giao đơn "
                                + event.orderCode()
                                + ". Hệ thống đang tìm Shipper khác.",
                        Map.of(
                                "type",
                                PushNotificationType
                                        .DELIVERY_ASSIGNMENT_CANCELLED
                                        .name(),
                                "assignmentId",
                                event.assignmentId().toString(),
                                "orderId",
                                event.orderId().toString(),
                                "orderCode",
                                event.orderCode()
                        )
                );

        sendToCustomers(
                event.customerId(),
                event.receiverCustomerId(),
                command
        );
    }

    private void sendToCustomers(
            Long customerId,
            Long receiverCustomerId,
            PushNotificationCommand command
    ) {
        Set<Long> recipientIds = new LinkedHashSet<>();

        if (customerId != null) {
            recipientIds.add(customerId);
        }

        if (receiverCustomerId != null) {
            recipientIds.add(receiverCustomerId);
        }

        for (Long recipientId : recipientIds) {
            pushSender.send(
                    AuthDomain.CUSTOMER,
                    recipientId,
                    command
            );
        }
    }
}