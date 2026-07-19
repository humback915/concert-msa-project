package com.concert.msa.project.domain.venue.controller;

import com.concert.msa.project.domain.venue.dto.response.VenueResponse;
import com.concert.msa.project.domain.venue.service.VenueService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/venues")
public class VenueController {

    private final VenueService venueService;

    @Operation(summary = "공연장 목록 조회", description = "전체 공연장 목록을 조회합니다.")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<VenueResponse>> getVenues() {
        return ApiResponse.ok(venueService.getVenues());
    }
}
