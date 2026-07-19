package com.concert.msa.project.domain.order.dto.response;

import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderInfoResponse {

    Long orderId;
    Long totalAmount;
    String status;
    List<Long> seatIds;
}
