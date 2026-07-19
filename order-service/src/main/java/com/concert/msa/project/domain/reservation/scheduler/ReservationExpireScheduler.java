package com.concert.msa.project.domain.reservation.scheduler;

import com.concert.msa.project.domain.reservation.service.ReservationService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationExpireScheduler {

    private final ReservationService reservationService;

    @Scheduled(fixedRateString = "${reservation.expire-schedule-rate}")
    public void expireOverdueReservations() {
        List<Long> expiredIds = reservationService.getExpiredReservationIds();
        for (Long reservationId : expiredIds) {
            log.info("[Scheduler] 만료 보정 처리 - reservationId={}", reservationId);
            reservationService.expireReservation(reservationId);
        }
    }
}
