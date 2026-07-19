package com.concert.msa.project.domain.reservation.dto.response;

import com.concert.msa.project.global.enums.ReservationStatus;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ReservationResponse {

    Long reservationId;
    Long userId;
    Long scheduleId;
    ReservationStatus status;
    LocalDateTime expiredDate;
    List<ReservationSeatResponse> seats;
}
