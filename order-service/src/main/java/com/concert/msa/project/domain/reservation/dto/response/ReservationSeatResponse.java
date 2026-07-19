package com.concert.msa.project.domain.reservation.dto.response;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ReservationSeatResponse {

    Long reservationSeatId;
    Long seatId;
    Long price;
}
