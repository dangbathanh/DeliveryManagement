package com.project.delivery.order.internal.mapper;

import com.project.delivery.order.api.dto.response.OrderRatingContext;
import com.project.delivery.order.internal.entity.Order;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderRatingContextMapper {

    @Mapping(target = "orderId", source = "id")
    @Mapping(target = "ownerCustomerId", source = "customerId")
    OrderRatingContext toContext(Order order);
}