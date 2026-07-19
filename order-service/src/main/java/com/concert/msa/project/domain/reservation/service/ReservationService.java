package com.concert.msa.project.domain.reservation.service;

import com.concert.msa.project.domain.reservation.dto.response.ReservationResponse;
import com.concert.msa.project.domain.reservation.entity.Reservation;
import com.concert.msa.project.domain.reservation.entity.ReservationSeat;
import com.concert.msa.project.domain.reservation.mapper.ReservationMapper;
import com.concert.msa.project.domain.reservation.repository.ReservationRepository;
import com.concert.msa.project.global.config.ReservationProperties;
import com.concert.msa.project.global.enums.ReservationStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.external.client.ConcertServiceClient;
import com.concert.msa.project.global.external.dto.response.SeatHoldResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cglib.core.Local;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class ReservationService {

    // Repository
    private final ReservationRepository reservationRepository;
    private final ReservationMapper reservationMapper;

    // External
    private final ConcertServiceClient concertServiceClient;

    // Redis
    private final RedisTemplate<String, String> redisTemplate;

    // Properties
    private final ReservationProperties reservationProperties;

    @Transactional
    public ReservationResponse holdSeat(Long userId, Long scheduleId, Long seatId) {
        // 1. concert-service에 좌석 hold 요청 (단일) + 가격 조회
        SeatHoldResponse seatHoldResponse = concertServiceClient.holdSeat(seatId);
        Long price = seatHoldResponse.getPrice();

        // 2. 기존 HOLDING 예약 조회 또는 새 예약 생성
        LocalDateTime nowDateTime = LocalDateTime.now();

        Reservation reservation = reservationRepository
                .findByUserIdAndScheduleIdAndStatus(userId, scheduleId, ReservationStatus.HOLDING)
                .orElseGet(() -> reservationRepository.save(Reservation.builder()
                        .userId(userId)
                        .scheduleId(scheduleId)
                        .status(ReservationStatus.HOLDING)
                        .expiredDate(nowDateTime.plusMinutes(reservationProperties.getHoldMinutes()))
                        .build()));

        // 3. 처리
        // 만료시간 갱신
        reservation.setExpiredDate(nowDateTime.plusMinutes(reservationProperties.getHoldMinutes()));

        ReservationSeat seat = ReservationSeat.builder()
                .reservation(reservation)
                .seatId(seatId)
                .price(price)
                .build();
        reservation.getSeats().add(seat); // 좌석 추가

        setExpireKey(reservation.getId()); // Redis TTL 설정

        return reservationMapper.toResponse(reservation);
    }

    @Transactional
    public void expireReservation(Long reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId).orElse(null);
        if (reservation == null || reservation.getStatus() != ReservationStatus.HOLDING) {
            log.warn("예약 정보가 없습니다. - reservationId={}", reservationId);
            return;
        }
        reservation.setStatus(ReservationStatus.EXPIRED);
        for (ReservationSeat seat : reservation.getSeats()) {
            concertServiceClient.releaseSeat(seat.getSeatId());
        }
        log.info("예약 만료 처리 완료 - reservationId={}, 좌석 {}개 release", reservationId, reservation.getSeats().size());
    }

    @Transactional(readOnly = true)
    public List<Long> getExpiredReservationIds() {
        return reservationRepository.findIdsByStatusAndExpiredDateBefore(ReservationStatus.HOLDING, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public ReservationResponse getHoldingReservation(Long userId, Long scheduleId) {
        Reservation reservation = reservationRepository.findByUserIdAndScheduleIdAndStatus(userId, scheduleId, ReservationStatus.HOLDING)
                .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_RESERVATION));
        return reservationMapper.toResponse(reservation);
    }

    private void setExpireKey(Long reservationId) {
        String key = reservationProperties.getExpireKeyPrefix() + reservationId;
        redisTemplate.opsForValue().set(key, String.valueOf(reservationId), reservationProperties.getHoldMinutes(), TimeUnit.MINUTES);
    }
}
