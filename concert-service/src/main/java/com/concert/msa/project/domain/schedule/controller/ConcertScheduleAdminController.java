package com.concert.msa.project.domain.schedule.controller;

import com.concert.msa.project.domain.schedule.dto.request.ConcertScheduleCreateRequest;
import com.concert.msa.project.domain.schedule.dto.response.ConcertScheduleResponse;
import com.concert.msa.project.domain.schedule.service.ConcertScheduleAdminService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/concerts/{concertId}/schedules")
@PreAuthorize("hasRole('ADMIN')")
public class ConcertScheduleAdminController {

    private final ConcertScheduleAdminService concertScheduleAdminService;

    @Operation(summary = "회차 추가", description = "콘서트에 회차를 추가하고 공연장 좌석 템플릿 기반으로 좌석을 일괄 생성합니다. (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ConcertScheduleResponse> createSchedule(@PathVariable Long concertId,
            @Valid @RequestBody ConcertScheduleCreateRequest request) {
        return ApiResponse.ok(concertScheduleAdminService.createSchedule(concertId, request));
    }
}
