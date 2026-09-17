package com.project.order_and_delivery_management.assignment.internal.repository;

public interface DeliveryAssignmentRoutingProjection {

    Long getAssignmentId();

    Long getOrderId();

    Long getShipperId();
}