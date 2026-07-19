package com.concert.msa.project.domain.reservation.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class SeatHoldRequest {

    @NotNull
    @Schema(description = "공연 회차 ID", example = "1")
    private Long scheduleId;

    @NotNull
    @Schema(description = "선점할 좌석 ID", example = "5")
    private Long seatId;
}
