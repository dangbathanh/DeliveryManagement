package com.project.order_and_delivery_management.order.internal.mapper;

import com.project.order_and_delivery_management.order.api.dto.response.DeliveryTrackingOrderContext;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderDeliveryTrackingMapper {

    @Mapping(target = "orderId", source = "id")
    DeliveryTrackingOrderContext toContext(Order order);
}