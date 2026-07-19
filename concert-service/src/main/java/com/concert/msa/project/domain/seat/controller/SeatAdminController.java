package com.concert.msa.project.domain.seat.controller;

import com.concert.msa.project.domain.seat.dto.request.SeatPriceUpdateRequest;
import com.concert.msa.project.domain.seat.dto.response.SeatResponse;
import com.concert.msa.project.domain.seat.service.SeatAdminService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/seats")
@PreAuthorize("hasRole('ADMIN')")
public class SeatAdminController {

    private final SeatAdminService seatAdminService;

    @Operation(summary = "좌석 가격 조정", description = "특정 좌석의 가격을 조정합니다. (ADMIN)")
    @PatchMapping("/{seatId}/price")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<SeatResponse> updateSeatPrice(@PathVariable Long seatId,
            @Valid @RequestBody SeatPriceUpdateRequest request) {
        return ApiResponse.ok(seatAdminService.updateSeatPrice(seatId, request));
    }
}
