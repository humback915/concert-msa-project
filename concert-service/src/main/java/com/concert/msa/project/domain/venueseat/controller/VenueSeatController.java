package com.concert.msa.project.domain.venueseat.controller;

import com.concert.msa.project.domain.venueseat.dto.response.VenueSeatResponse;
import com.concert.msa.project.domain.venueseat.service.VenueSeatService;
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
@RequestMapping("/api/venues/{venueId}/seats")
public class VenueSeatController {

    private final VenueSeatService venueSeatService;

    @Operation(summary = "좌석 템플릿 조회", description = "특정 공연장의 좌석 템플릿 목록을 조회합니다.")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<VenueSeatResponse>> getVenueSeats(@PathVariable Long venueId) {
        return ApiResponse.ok(venueSeatService.getVenueSeats(venueId));
    }
}
