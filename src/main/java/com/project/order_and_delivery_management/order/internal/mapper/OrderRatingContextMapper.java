package com.project.order_and_delivery_management.order.internal.mapper;

import com.project.order_and_delivery_management.order.api.dto.response.OrderRatingContext;
import com.project.order_and_delivery_management.order.internal.entity.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderRatingContextMapper {

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "ownerCustomerId", source = "customerId")
    OrderRatingContext toContext(Order order);
}