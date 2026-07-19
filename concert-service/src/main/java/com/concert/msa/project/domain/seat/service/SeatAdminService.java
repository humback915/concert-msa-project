package com.concert.msa.project.domain.seat.service;

import com.concert.msa.project.domain.seat.dto.request.SeatPriceUpdateRequest;
import com.concert.msa.project.domain.seat.dto.response.SeatResponse;
import com.concert.msa.project.domain.seat.entity.Seat;
import com.concert.msa.project.domain.seat.mapper.SeatMapper;
import com.concert.msa.project.domain.seat.repository.SeatRepository;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SeatAdminService {

    // Repository
    private final SeatRepository seatRepository;

    // Mapper
    private final SeatMapper seatMapper;

    @Transactional
    public SeatResponse updateSeatPrice(Long seatId, SeatPriceUpdateRequest request) {

        Seat seat = findSeatById(seatId);
        seat.setPrice(request.getPrice());

        return seatMapper.toResponse(seat);
    }

    private Seat findSeatById(Long seatId) {
        return seatRepository.findById(seatId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_SEAT));
    }
}
