package com.project.delivery.assignment.internal.service;

import com.project.delivery.assignment.internal.config.AssignmentMatchingProperties;
import com.project.delivery.assignment.internal.entity.OrderMatching;
import com.project.delivery.assignment.internal.repository.DeliveryOfferRepository;
import com.project.delivery.assignment.internal.repository.OrderMatchingRepository;
import com.project.delivery.core.constant.OrderMatchingStatus;
import com.project.delivery.core.constant.OrderStatus;
import com.project.delivery.order.api.dto.response.AssignmentOrderStateSnapshot;
import com.project.delivery.order.api.service.OrderAssignmentService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CustomerMatchingRetryTransactionalServiceTest {

    @Test
    void retry_whenMatchingIsMissing_createsIt() {
        OrderAssignmentService orderService = mock();
        OrderMatchingRepository matchingRepository = mock();
        ApplicationEventPublisher eventPublisher = mock();
        AssignmentMatchingProperties properties = new AssignmentMatchingProperties();
        properties.setSearchWindow(Duration.ofMinutes(30));
        AssignmentOrderStateSnapshot order = mock();
        when(order.status()).thenReturn(OrderStatus.CREATED);
        when(order.orderId()).thenReturn(5L);
        when(orderService.lockOwnedForMatchingRetry(5L, 7L)).thenReturn(order);
        when(matchingRepository.findByOrderIdForUpdate(5L)).thenReturn(Optional.empty());
        when(matchingRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        new CustomerMatchingRetryTransactionalService(
                orderService,
                matchingRepository,
                mock(DeliveryOfferRepository.class),
                properties,
                eventPublisher,
                new OrderMatchingInitializationService(orderService, matchingRepository, properties)
        ).retry(5L, 7L);

        ArgumentCaptor<OrderMatching> saved = ArgumentCaptor.forClass(OrderMatching.class);
        verify(matchingRepository).saveAndFlush(saved.capture());
        assertEquals(5L, saved.getValue().getOrderId());
        assertEquals(OrderMatchingStatus.OFFERING, saved.getValue().getStatus());
        verifyNoInteractions(eventPublisher);
    }
}
