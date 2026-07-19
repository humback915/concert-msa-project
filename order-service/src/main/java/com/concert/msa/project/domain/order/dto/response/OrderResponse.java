package com.concert.msa.project.domain.order.dto.response;

import com.concert.msa.project.global.enums.OrderStatus;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderResponse {

    Long orderId;
    Long userId;
    Long reservationId;
    Long totalAmount;
    Long discountAmount;
    OrderStatus status;
    List<OrderItemResponse> items;
}
