package com.concert.msa.project.global.external.client;

import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.external.dto.response.SeatHoldResponse;
import com.concert.msa.project.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
@RequiredArgsConstructor
public class ConcertServiceClient {

    private final RestClient restClient;

    public void releaseSeat(Long seatId) {
        log.info("[Concert API] 좌석 release 요청 - seatId={}", seatId);
        try {
            restClient.patch()
                    .uri("/api/seats/{seatId}/release", seatId)
                    .retrieve()
                    .toBodilessEntity();
            log.info("[Concert API] 좌석 release 성공 - seatId={}", seatId);
        } catch (Exception e) {
            log.error("[Concert API] 좌석 release 실패 - seatId={}, error={}", seatId, e.getMessage());
        }
    }

    public SeatHoldResponse holdSeat(Long seatId) {
        log.info("[Concert API] 좌석 hold 요청 - seatId={}", seatId);
        try {
            ApiResponse<SeatHoldResponse> response = restClient.patch()
                    .uri("/api/seats/{seatId}/hold", seatId)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (response != null && response.getData() != null) {
                log.info("[Concert API] 좌석 hold 성공 - seatId={}, price={}", seatId, response.getData().getPrice());
                return response.getData();
            }
            log.warn("[Concert API] 좌석 hold 응답 없음 - seatId={}", seatId);
            throw new DomainException(DomainExceptionCode.SEAT_HOLD_FAILED);
        } catch (DomainException e) {
            throw e;
        } catch (Exception e) {
            log.error("[Concert API] 좌석 hold 실패 - seatId={}, error={}", seatId, e.getMessage());
            throw new DomainException(DomainExceptionCode.SEAT_HOLD_FAILED);
        }
    }
}
