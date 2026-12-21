package com.project.delivery.outbox.internal.repository;

import com.project.delivery.outbox.internal.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
}
