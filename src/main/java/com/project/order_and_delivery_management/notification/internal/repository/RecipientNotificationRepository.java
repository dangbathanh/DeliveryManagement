package com.project.order_and_delivery_management.notification.internal.repository;

import com.project.order_and_delivery_management.core.constant.AuthDomain;
import com.project.order_and_delivery_management.core.constant.NotificationCategory;
import com.project.order_and_delivery_management.notification.internal.entity.RecipientNotification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecipientNotificationRepository
        extends JpaRepository<RecipientNotification, Long> {

    List<RecipientNotification>
    findByAuthDomainAndSubjectId(
            AuthDomain authDomain,
            Long subjectId,
            Pageable pageable
    );

    List<RecipientNotification>
    findByAuthDomainAndSubjectIdAndCategory(
            AuthDomain authDomain,
            Long subjectId,
            NotificationCategory category,
            Pageable pageable
    );
}