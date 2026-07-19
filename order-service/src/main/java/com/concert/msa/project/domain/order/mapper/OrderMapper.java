package com.concert.msa.project.domain.order.mapper;

import com.concert.msa.project.domain.order.dto.response.OrderItemResponse;
import com.concert.msa.project.domain.order.dto.response.OrderResponse;
import com.concert.msa.project.domain.order.entity.Order;
import com.concert.msa.project.domain.order.entity.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    @Mapping(source = "id", target = "orderId")
    @Mapping(source = "orderItems", target = "items")
    OrderResponse toResponse(Order order);

    @Mapping(source = "id", target = "orderItemId")
    OrderItemResponse toItemResponse(OrderItem orderItem);
}
