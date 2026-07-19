package com.concert.msa.project.domain.reservation.listener;

import com.concert.msa.project.domain.reservation.service.ReservationService;
import com.concert.msa.project.global.config.ReservationProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationExpireListener implements MessageListener {

    private final ReservationService reservationService;
    private final ReservationProperties reservationProperties;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        String expiredKey = new String(message.getBody());
        String prefix = reservationProperties.getExpireKeyPrefix();
        if (!expiredKey.startsWith(prefix)) { return; }

        Long reservationId = Long.parseLong(expiredKey.substring(prefix.length()));

        log.info("[Redis TTL] 예약 만료 이벤트 수신 - reservationId={}", reservationId);
        reservationService.expireReservation(reservationId);
    }
}
