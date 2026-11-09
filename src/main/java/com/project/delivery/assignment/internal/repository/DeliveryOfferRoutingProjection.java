package com.project.delivery.assignment.internal.repository;

public interface DeliveryOfferRoutingProjection {

    Long getOfferId();

    Long getOrderId();

    Long getMatchingId();

    Long getShipperId();
}