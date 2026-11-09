package com.project.delivery.assignment.internal.mapper;

import com.project.delivery.assignment.api.dto.response.DeliveryTrackingAssignmentContext;
import com.project.delivery.assignment.internal.entity.DeliveryAssignment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DeliveryTrackingAssignmentMapper {

    @Mapping(target = "assignmentId", source = "id")
    DeliveryTrackingAssignmentContext toContext(
            DeliveryAssignment assignment
    );
}