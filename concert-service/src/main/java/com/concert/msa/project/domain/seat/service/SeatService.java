package com.concert.msa.project.domain.seat.service;

import com.concert.msa.project.domain.schedule.entity.ConcertSchedule;
import com.concert.msa.project.domain.schedule.repository.ConcertScheduleRepository;
import com.concert.msa.project.domain.seat.dto.response.SeatResponse;
import com.concert.msa.project.domain.seat.entity.Seat;
import com.concert.msa.project.domain.seat.mapper.SeatMapper;
import com.concert.msa.project.domain.seat.repository.SeatRepository;
import com.concert.msa.project.global.enums.SeatStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SeatService {

    private static final String SEAT_LOCK_PREFIX = "seat:lock:";
    private static final Duration LOCK_TTL = Duration.ofSeconds(5);

    // Repository
    private final SeatRepository seatRepository;
    private final ConcertScheduleRepository concertScheduleRepository;

    // Mapper
    private final SeatMapper seatMapper;

    private final RedisTemplate<String, String> redisTemplate;

    @Transactional(readOnly = true)
    public List<SeatResponse> getSeats(Long scheduleId) {
        ConcertSchedule schedule = concertScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_SCHEDULE));
        return schedule.getSeats().stream()
                .map(seatMapper::toResponse)
                .toList();
    }

    @Transactional
    public SeatResponse holdSeat(Long seatId) {
        String lockKey = SEAT_LOCK_PREFIX + seatId;
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, "locked", LOCK_TTL);

        if (!Boolean.TRUE.equals(acquired)) {
            throw new DomainException(DomainExceptionCode.SEAT_NOT_AVAILABLE);
        }

        try {
            Seat seat = seatRepository.findByIdForUpdate(seatId)
                    .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_SEAT));

            if (seat.getStatus() != SeatStatus.AVAILABLE) {
                throw new DomainException(DomainExceptionCode.SEAT_NOT_AVAILABLE);
            }

            seat.setStatus(SeatStatus.TEMPORARILY_HELD);
            return seatMapper.toResponse(seat);
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    @Transactional
    public void soldSeat(Long seatId) {
        Seat seat = findSeatById(seatId);
        if (seat.getStatus() != SeatStatus.TEMPORARILY_HELD) {
            throw new DomainException(DomainExceptionCode.SEAT_NOT_HELD);
        }
        seat.setStatus(SeatStatus.SOLD);
    }

    @Transactional
    public void releaseSeat(Long seatId) {
        Seat seat = findSeatById(seatId);
        if (seat.getStatus() == SeatStatus.AVAILABLE) {
            return;
        }
        seat.setStatus(SeatStatus.AVAILABLE);
    }

    private Seat findSeatById(Long seatId) {
        return seatRepository.findById(seatId)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_SEAT));
    }
}
