package com.concert.msa.project.domain.order.dto.request;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderCancelRequest {

    @NotEmpty(message = "취소할 주문 항목 ID를 선택해주세요.")
    List<Long> orderItemIds;
}
