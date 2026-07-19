package com.concert.msa.project.domain.reservation.mapper;

import com.concert.msa.project.domain.reservation.dto.response.ReservationResponse;
import com.concert.msa.project.domain.reservation.dto.response.ReservationSeatResponse;
import com.concert.msa.project.domain.reservation.entity.Reservation;
import com.concert.msa.project.domain.reservation.entity.ReservationSeat;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReservationMapper {

    default ReservationResponse toResponse(Reservation reservation) {
        List<ReservationSeatResponse> seatResponses = reservation.getSeats().stream()
                .map(this::toSeatResponse)
                .toList();
        return ReservationResponse.builder()
                .reservationId(reservation.getId())
                .userId(reservation.getUserId())
                .scheduleId(reservation.getScheduleId())
                .status(reservation.getStatus())
                .expiredDate(reservation.getExpiredDate())
                .seats(seatResponses)
                .build();
    }

    @Mapping(source = "id", target = "reservationSeatId")
    ReservationSeatResponse toSeatResponse(ReservationSeat reservationSeat);
}
