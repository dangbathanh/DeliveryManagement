package com.project.order_and_delivery_management.assignment.internal.repository;

public interface DeliveryOfferRoutingProjection {

    Long getOfferId();

    Long getOrderId();

    Long getMatchingId();

    Long getShipperId();
}