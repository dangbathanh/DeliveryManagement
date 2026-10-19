package com.project.order_and_delivery_management.notification.internal.mapper;

import com.project.order_and_delivery_management.notification.api.dto.response.NotificationHistoryResponse;
import com.project.order_and_delivery_management.notification.internal.entity.RecipientNotification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RecipientNotificationMapper {

    @Mapping(
            source = "id",
            target = "notificationId"
    )
    NotificationHistoryResponse toResponse(
            RecipientNotification notification
    );
}