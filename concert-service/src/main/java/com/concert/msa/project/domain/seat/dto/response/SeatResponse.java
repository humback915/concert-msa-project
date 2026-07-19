package com.concert.msa.project.domain.seat.dto.response;

import com.concert.msa.project.global.enums.SeatStatus;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SeatResponse {

    Long seatId;
    Long scheduleId;
    Long venueSeatId;
    String section;
    String seatRow;
    String seatNumber;
    Long price;
    SeatStatus status;
}
