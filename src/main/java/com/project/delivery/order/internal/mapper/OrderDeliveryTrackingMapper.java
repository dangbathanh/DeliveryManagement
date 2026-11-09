package com.project.delivery.order.internal.mapper;

import com.project.delivery.order.api.dto.response.DeliveryTrackingOrderContext;
import com.project.delivery.order.internal.entity.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderDeliveryTrackingMapper {

    @Mapping(target = "orderId", source = "id")
    DeliveryTrackingOrderContext toContext(Order order);
}