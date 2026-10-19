package com.project.order_and_delivery_management.notification.internal.listener;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.NotificationCategory;
import com.project.order_and_delivery_management.core.constant.PushNotificationType;
import com.project.order_and_delivery_management.notification.internal.model.PushNotificationCommand;
import com.project.order_and_delivery_management.notification.internal.service.NotificationDispatchService;
import com.project.order_and_delivery_management.order.api.event.*;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class OrderNotificationListener {

    private final NotificationDispatchService
            notificationDispatcher;

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleOrderCreated(
            OrderCreatedEvent event
    ) {
        if (event.receiverCustomerId() == null) {
            return;
        }

        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType.ORDER_CREATED,
                        "Bạn có đơn giao hàng mới",
                        "Đơn " + event.orderCode()
                                + " đã được tạo.",
                        Map.of(
                                "orderId",
                                event.orderId().toString(),
                                "orderCode",
                                event.orderCode()
                        )
                );

        notificationDispatcher.dispatch(
                AuthDomain.CUSTOMER,
                event.receiverCustomerId(),
                command,
                event.occurredAt()
        );
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePaymentConfirmed(
            OrderPaymentConfirmedEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType
                                .ORDER_PAYMENT_CONFIRMED,
                        "Đơn hàng đã thanh toán",
                        "Đơn " + event.orderCode()
                                + " đã được thanh toán thành công.",
                        Map.of(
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
    public void handleOrderCancelled(
            OrderCancelledEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType.ORDER_CANCELLED,
                        "Đơn hàng đã bị hủy",
                        "Đơn " + event.orderCode()
                                + " đã bị hủy.",
                        Map.of(
                                "orderId",
                                event.orderId().toString(),
                                "orderCode",
                                event.orderCode(),
                                "cancelledBy",
                                event.cancelledBy().name()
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
    public void handleOrderAssigned(
            OrderAssignedEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType.ORDER_ASSIGNED,
                        "Đã tìm thấy Shipper",
                        "Đơn " + event.orderCode()
                                + " đã được Shipper nhận giao.",
                        Map.of(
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
    public void handleDeliveryStarted(
            OrderDeliveryStartedEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType.ORDER_IN_DELIVERY,
                        "Đơn hàng đang được giao",
                        "Shipper đang giao đơn "
                                + event.orderCode()
                                + " tới người nhận.",
                        Map.of(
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
    public void handleDelivered(
            OrderDeliveredEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType.ORDER_DELIVERED,
                        "Giao hàng thành công",
                        "Đơn " + event.orderCode()
                                + " đã được giao thành công.",
                        Map.of(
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
    public void handleReturnStarted(
            OrderReturnStartedEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType.ORDER_RETURNING,
                        "Đơn hàng đang được hoàn",
                        "Đơn " + event.orderCode()
                                + " giao không thành công. "
                                + "Shipper đang hoàn hàng về người gửi.",
                        Map.of(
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
    public void handleReturned(
            OrderReturnedEvent event
    ) {
        PushNotificationCommand command =
                new PushNotificationCommand(
                        NotificationCategory.ORDER,
                        PushNotificationType.ORDER_RETURNED,
                        "Đơn hàng đã hoàn thành hoàn trả",
                        "Shipper đã xác nhận hoàn trả đơn "
                                + event.orderCode()
                                + " cho người gửi.",
                        Map.of(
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