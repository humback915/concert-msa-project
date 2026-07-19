package com.concert.msa.project.domain.seat.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SeatPriceUpdateRequest {

    @NotNull(message = "가격은 필수입니다.")
    Long price;
}
