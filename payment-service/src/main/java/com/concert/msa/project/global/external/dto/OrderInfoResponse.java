package com.concert.msa.project.global.external.dto;

import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderInfoResponse {

    Long orderId;
    Long totalAmount;
    String status;
    List<Long> seatIds;
}
