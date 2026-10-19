package com.project.order_and_delivery_management.notification.internal.listener;

import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentCancelledEvent;
import com.project.order_and_delivery_management.assignment.api.event.DeliveryAssignmentCreatedEvent;
import com.project.order_and_delivery_management.assignment.api.event.DeliveryOfferCreatedEvent;
import com.project.order_and_delivery_management.assignment.api.event.OrderMatchingExhaustedEvent;
import com.project.order_and_delivery_management.assignment.api.event.OrderMatchingRetriedEvent;
import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.DeliveryAssignmentCancelledBy;
import com.project.order_and_delivery_management.core.constant.NotificationCategory;
import com.project.order_and_delivery_management.core.constant.PushNotificationType;
import com.project.order_and_delivery_management.notification.internal.model.PushNotificationCommand;
import com.project.order_and_delivery_management.notification.internal.service.NotificationDispatchService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class AssignmentNotificationListener {

    private final NotificationDispatchService
            notificationDispatcher;

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleOfferCreated(
            DeliveryOfferCreatedEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType
                                .DELIVERY_OFFER_CREATED,
                        "Có đề xuất giao hàng mới",
                        "Bạn có đề xuất giao đơn "
                                + event.orderCode()
                                + ". Hãy phản hồi trước khi hết hạn.",
                        Map.of(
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

        notificationDispatcher.dispatch(
                AuthDomain.SHIPPER,
                event.shipperId(),
                command,
                event.occurredAt()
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

        data.put("orderId", event.orderId().toString());
        data.put("orderCode", event.orderCode());
        data.put(
                "assignmentId",
                event.assignmentId().toString()
        );

        if (event.offerId() != null) {
            data.put(
                    "offerId",
                    event.offerId().toString()
            );
        }

        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType
                                .DELIVERY_ASSIGNMENT_CREATED,
                        event.offerId() == null
                                ? "Bạn được phân công đơn giao hàng"
                                : "Nhận đơn thành công",
                        "Bạn được phân công giao đơn "
                                + event.orderCode() + ".",
                        data
                );

        notificationDispatcher.dispatch(
                AuthDomain.SHIPPER,
                event.shipperId(),
                command,
                event.occurredAt()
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
                        NotificationCategory.ORDER,
                        PushNotificationType
                                .ORDER_MATCHING_EXHAUSTED,
                        "Chưa tìm thấy Shipper",
                        "Đơn " + event.orderCode()
                                + " chưa tìm được Shipper. "
                                + "Bạn có thể thử tìm lại hoặc hủy đơn.",
                        Map.of(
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
                command,
                event.occurredAt()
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
                        NotificationCategory.ORDER,
                        PushNotificationType
                                .ORDER_MATCHING_RETRIED,
                        "Đang tìm lại Shipper",
                        "Hệ thống đang tìm lại Shipper cho đơn "
                                + event.orderCode() + ".",
                        Map.of(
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
                command,
                event.occurredAt()
        );
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleAssignmentCancelled(
            DeliveryAssignmentCancelledEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType
                                .DELIVERY_ASSIGNMENT_CANCELLED,
                        event.cancelledBy()
                                == DeliveryAssignmentCancelledBy.ADMIN
                                ? "Phân công đã được thay đổi"
                                : "Shipper đã hủy nhận đơn",
                        event.cancelledBy()
                                == DeliveryAssignmentCancelledBy.ADMIN
                                ? "Admin đã điều phối lại đơn "
                                + event.orderCode() + "."
                                : "Shipper đã hủy giao đơn "
                                + event.orderCode()
                                + ". Hệ thống đang tìm Shipper khác.",
                        Map.of(
                                "assignmentId",
                                event.assignmentId().toString(),
                                "orderId",
                                event.orderId().toString(),
                                "orderCode",
                                event.orderCode()
                        )
                );

        if (event.cancelledBy()
                == DeliveryAssignmentCancelledBy.ADMIN) {
            notificationDispatcher.dispatch(
                    AuthDomain.SHIPPER,
                    event.shipperId(),
                    command,
                    event.occurredAt()
            );

            return;
        }

        sendToCustomers(
                event.customerId(),
                event.receiverCustomerId(),
                command,
                event.occurredAt()
        );
    }

    private void sendToCustomers(
            Long customerId,
            Long receiverCustomerId,
            PushNotificationCommand command,
            Instant occurredAt
    ) {
        Set<Long> recipientIds = new LinkedHashSet<>();

        if (customerId != null) {
            recipientIds.add(customerId);
        }

        if (receiverCustomerId != null) {
            recipientIds.add(receiverCustomerId);
        }

        for (Long recipientId : recipientIds) {
            notificationDispatcher.dispatch(
                    AuthDomain.CUSTOMER,
                    recipientId,
                    command,
                    occurredAt
            );
        }
    }
}