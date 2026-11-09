package com.project.delivery.notification.internal.repository;

import com.project.delivery.core.constant.AccountType;
import com.project.delivery.core.constant.NotificationCategory;
import com.project.delivery.notification.internal.entity.RecipientNotification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecipientNotificationRepository
        extends JpaRepository<RecipientNotification, Long> {

    List<RecipientNotification>
    findByAccountTypeAndSubjectId(
            AccountType accountType,
            Long subjectId,
            Pageable pageable
    );

    List<RecipientNotification>
    findByAccountTypeAndSubjectIdAndCategory(
            AccountType accountType,
            Long subjectId,
            NotificationCategory category,
            Pageable pageable
    );
}