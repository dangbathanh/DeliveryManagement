package com.project.delivery.tracking.internal.listener;

import com.project.delivery.assignment.api.event.DeliveryAssignmentCancelledEvent;
import com.project.delivery.assignment.api.event.DeliveryAssignmentUpdatedEvent;
import com.project.delivery.core.constant.DeliveryAssignmentUpdateType;
import com.project.delivery.core.service.RedisService;
import com.project.delivery.tracking.internal.util.DeliveryTrackingRedisKeyFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class DeliveryTrackingLifecycleListener {

    private final RedisService redisService;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCancelled(
            DeliveryAssignmentCancelledEvent event
    ) {
        deleteAll(event.assignmentId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleUpdated(
            DeliveryAssignmentUpdatedEvent event
    ) {
        if (event.updateType()
                == DeliveryAssignmentUpdateType.RETURN_STARTED) {
            // Buộc lần cập nhật tiếp theo nạp lại session owner-only.
            redisService.delete(
                    DeliveryTrackingRedisKeyFactory.sessionKey(
                            event.assignmentId()
                    )
            );
            return;
        }

        if (event.updateType()
                == DeliveryAssignmentUpdateType.DELIVERY_COMPLETED
                || event.updateType()
                == DeliveryAssignmentUpdateType.RETURN_COMPLETED) {
            deleteAll(event.assignmentId());
        }
    }

    private void deleteAll(Long assignmentId) {
        redisService.deleteAll(
                java.util.List.of(
                        DeliveryTrackingRedisKeyFactory.sessionKey(
                                assignmentId
                        ),
                        DeliveryTrackingRedisKeyFactory.locationKey(
                                assignmentId
                        )
                )
        );
    }
}