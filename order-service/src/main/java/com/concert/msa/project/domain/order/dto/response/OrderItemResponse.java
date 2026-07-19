package com.concert.msa.project.domain.order.dto.response;

import com.concert.msa.project.global.enums.OrderItemStatus;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderItemResponse {

    Long orderItemId;
    Long seatId;
    Long price;
    OrderItemStatus status;
}
