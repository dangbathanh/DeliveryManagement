package com.project.order_and_delivery_management.assignment.internal.mapper;

import com.project.order_and_delivery_management.assignment.api.dto.response.DeliveryTrackingAssignmentContext;
import com.project.order_and_delivery_management.assignment.internal.entity.DeliveryAssignment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DeliveryTrackingAssignmentMapper {

    @Mapping(target = "assignmentId", source = "id")
    DeliveryTrackingAssignmentContext toContext(
            DeliveryAssignment assignment
    );
}