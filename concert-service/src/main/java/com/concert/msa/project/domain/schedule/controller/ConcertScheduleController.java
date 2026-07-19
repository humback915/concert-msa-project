package com.concert.msa.project.domain.schedule.controller;

import com.concert.msa.project.domain.schedule.dto.response.ConcertScheduleResponse;
import com.concert.msa.project.domain.schedule.service.ConcertScheduleService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/concerts/{concertId}/schedules")
public class ConcertScheduleController {

    private final ConcertScheduleService concertScheduleService;

    @Operation(summary = "회차 목록 조회", description = "특정 콘서트의 회차 목록을 조회합니다.")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<ConcertScheduleResponse>> getSchedules(
            @PathVariable Long concertId) {
        return ApiResponse.ok(concertScheduleService.getSchedules(concertId));
    }
}
