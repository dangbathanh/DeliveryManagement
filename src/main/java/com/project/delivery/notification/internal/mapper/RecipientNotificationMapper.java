package com.project.delivery.notification.internal.mapper;

import com.project.delivery.notification.api.dto.response.NotificationHistoryResponse;
import com.project.delivery.notification.internal.entity.RecipientNotification;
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