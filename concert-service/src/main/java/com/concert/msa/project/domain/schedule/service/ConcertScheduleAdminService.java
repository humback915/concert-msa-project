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
public class ConcertScheduleAdminService {

  // Repository
  private final ConcertRepository concertRepository;

  // Mapper
  private final ConcertScheduleMapper concertScheduleMapper;

  @Transactional
  public ConcertScheduleResponse createSchedule(Long concertId,
      ConcertScheduleCreateRequest request) {
    Concert concert = findConcert(concertId);

    ConcertSchedule schedule = ConcertSchedule.builder()
        .concert(concert)
        .performanceDate(request.getPerformanceDate())
        .bookingStartDate(request.getBookingStartDate())
        .bookingEndDate(request.getBookingEndDate())
        .status(ScheduleStatus.AVAILABLE)
        .build();

    // 공연장 좌석 템플릿 기반 좌석 일괄 생성
    concert.getVenue().getVenueSeats().forEach(vs ->
        schedule.getSeats().add(Seat.builder()
            .schedule(schedule)
            .venueSeat(vs)
            .price(request.getDefaultPrice())
            .status(SeatStatus.AVAILABLE)
            .build()));

    concert.getSchedules().add(schedule);

    return concertScheduleMapper.toResponse(schedule);
  }

  private Concert findConcert(Long concertId) {
    return concertRepository.findById(concertId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CONCERT));
  }

}
