package com.concert.msa.project.domain.schedule.service;

import com.concert.msa.project.domain.concert.entity.Concert;
import com.concert.msa.project.domain.concert.repository.ConcertRepository;
import com.concert.msa.project.domain.schedule.dto.request.ConcertScheduleCreateRequest;
import com.concert.msa.project.domain.schedule.dto.response.ConcertScheduleResponse;
import com.concert.msa.project.domain.schedule.entity.ConcertSchedule;
import com.concert.msa.project.domain.schedule.mapper.ConcertScheduleMapper;
import com.concert.msa.project.domain.seat.entity.Seat;
import com.concert.msa.project.global.enums.ScheduleStatus;
import com.concert.msa.project.global.enums.SeatStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConcertScheduleService {

    // Repository
    private final ConcertRepository concertRepository;

    // Mapper
    private final ConcertScheduleMapper concertScheduleMapper;

    @Transactional(readOnly = true)
    public java.util.List<ConcertScheduleResponse> getSchedules(Long concertId) {
        Concert concert = findConcert(concertId);
        return concert.getSchedules().stream()
                .map(concertScheduleMapper::toResponse)
                .toList();
    }

    private Concert findConcert(Long concertId) {
        return concertRepository.findById(concertId)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CONCERT));
    }
}
