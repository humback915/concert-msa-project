package com.concert.msa.project.domain.reservation.controller;

import com.concert.msa.project.domain.reservation.dto.request.SeatHoldRequest;
import com.concert.msa.project.domain.reservation.dto.response.ReservationResponse;
import com.concert.msa.project.domain.reservation.service.ReservationService;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    @Operation(summary = "좌석 선점", description = "좌석 1개를 선점하고, 첫 좌석이면 예약을 생성하고 추가 좌석이면 기존 예약에 추가합니다.")
    @PostMapping("/hold")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReservationResponse> holdSeat(@Valid @RequestBody SeatHoldRequest request,
            HttpServletRequest httpRequest) {
        Long userId = getUserId(httpRequest);
        return ApiResponse.ok(reservationService.holdSeat(userId, request.getScheduleId(), request.getSeatId()));
    }

    @Operation(summary = "현재 예약 조회", description = "해당 회차에서 현재 선점 중인 예약을 조회합니다.")
    @GetMapping("/schedules/{scheduleId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<ReservationResponse> getHoldingReservation(@PathVariable Long scheduleId,
            HttpServletRequest httpRequest) {
        Long userId = getUserId(httpRequest);
        return ApiResponse.ok(reservationService.getHoldingReservation(userId, scheduleId));
    }

    private Long getUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            throw new DomainException(DomainExceptionCode.UNAUTHORIZED);
        }
        return (Long) session.getAttribute("userId");
    }
}
