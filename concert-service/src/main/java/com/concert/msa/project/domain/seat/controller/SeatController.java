package com.concert.msa.project.domain.seat.controller;

import com.concert.msa.project.domain.seat.dto.response.SeatResponse;
import com.concert.msa.project.domain.seat.service.SeatService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/seats")
public class SeatController {

    private final SeatService seatService;

    @Operation(summary = "좌석 목록 조회", description = "특정 회차의 좌석 목록을 VenueSeat 정보와 함께 조회합니다.")
    @GetMapping("/schedules/{scheduleId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<SeatResponse>> getSeats(@PathVariable Long scheduleId) {
        return ApiResponse.ok(seatService.getSeats(scheduleId));
    }

    @Operation(summary = "좌석 임시 선점", description = "좌석을 임시 선점(TEMPORARILY_HELD) 상태로 변경하고 좌석 정보를 반환합니다.")
    @PatchMapping("/{seatId}/hold")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<SeatResponse> holdSeat(@PathVariable Long seatId) {
        return ApiResponse.ok(seatService.holdSeat(seatId));
    }

    @Operation(summary = "좌석 판매 확정", description = "좌석을 판매 완료(SOLD) 상태로 변경합니다.")
    @PatchMapping("/{seatId}/sold")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> soldSeat(@PathVariable Long seatId) {
        seatService.soldSeat(seatId);
        return ApiResponse.ok();
    }

    @Operation(summary = "좌석 복원", description = "좌석을 예매 가능(AVAILABLE) 상태로 복원합니다.")
    @PatchMapping("/{seatId}/release")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> releaseSeat(@PathVariable Long seatId) {
        seatService.releaseSeat(seatId);
        return ApiResponse.ok();
    }
}
