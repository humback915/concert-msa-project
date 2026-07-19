package com.concert.msa.project.domain.seat.mapper;

import com.concert.msa.project.domain.seat.dto.response.SeatResponse;
import com.concert.msa.project.domain.seat.entity.Seat;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SeatMapper {

    default SeatResponse toResponse(Seat seat) {
        return SeatResponse.builder()
                .seatId(seat.getId())
                .scheduleId(seat.getSchedule().getId())
                .venueSeatId(seat.getVenueSeat().getId())
                .section(seat.getVenueSeat().getSection())
                .seatRow(seat.getVenueSeat().getSeatRow())
                .seatNumber(seat.getVenueSeat().getSeatNumber())
                .price(seat.getPrice())
                .status(seat.getStatus())
                .build();
    }
}
