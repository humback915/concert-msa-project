package com.concert.msa.project.domain.venueseat.controller;

import com.concert.msa.project.domain.venueseat.dto.request.VenueSeatCreateRequest;
import com.concert.msa.project.domain.venueseat.dto.request.VenueSeatUpdateRequest;
import com.concert.msa.project.domain.venueseat.dto.response.VenueSeatResponse;
import com.concert.msa.project.domain.venueseat.service.VenueSeatService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/venues/{venueId}/seats")
@PreAuthorize("hasRole('ADMIN')")
public class VenueSeatAdminController {

    private final VenueSeatService venueSeatService;

    @Operation(summary = "좌석 템플릿 추가", description = "공연장에 좌석 템플릿을 추가합니다. (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<VenueSeatResponse> createVenueSeat(@PathVariable Long venueId,
            @Valid @RequestBody VenueSeatCreateRequest request) {
        return ApiResponse.ok(venueSeatService.createVenueSeat(venueId, request));
    }

    @Operation(summary = "좌석 템플릿 수정", description = "좌석 템플릿 정보를 수정합니다. (ADMIN)")
    @PutMapping("/{venueSeatId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<VenueSeatResponse> updateVenueSeat(@PathVariable Long venueId,
            @PathVariable Long venueSeatId, @Valid @RequestBody VenueSeatUpdateRequest request) {
        return ApiResponse.ok(venueSeatService.updateVenueSeat(venueId, venueSeatId, request));
    }

    @Operation(summary = "좌석 템플릿 삭제", description = "좌석 템플릿을 삭제합니다. (ADMIN)")
    @DeleteMapping("/{venueSeatId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> deleteVenueSeat(@PathVariable Long venueId,
            @PathVariable Long venueSeatId) {
        venueSeatService.deleteVenueSeat(venueId, venueSeatId);
        return ApiResponse.ok();
    }
}
