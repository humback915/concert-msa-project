package com.concert.msa.project.domain.venue.controller;

import com.concert.msa.project.domain.venue.dto.request.VenueCreateRequest;
import com.concert.msa.project.domain.venue.dto.request.VenueUpdateRequest;
import com.concert.msa.project.domain.venue.dto.response.VenueResponse;
import com.concert.msa.project.domain.venue.service.VenueAdminService;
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
@RequestMapping("/api/venues")
@PreAuthorize("hasRole('ADMIN')")
public class VenueAdminController {

    private final VenueAdminService venueAdminService;

    @Operation(summary = "공연장 등록", description = "새로운 공연장을 등록합니다. (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<VenueResponse> createVenue(@Valid @RequestBody VenueCreateRequest request) {
        return ApiResponse.ok(venueAdminService.createVenue(request));
    }

    @Operation(summary = "공연장 수정", description = "공연장 정보를 수정합니다. (ADMIN)")
    @PutMapping("/{venueId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<VenueResponse> updateVenue(@PathVariable Long venueId,
            @Valid @RequestBody VenueUpdateRequest request) {
        return ApiResponse.ok(venueAdminService.updateVenue(venueId, request));
    }

    @Operation(summary = "공연장 삭제", description = "공연장을 삭제합니다. 연결된 콘서트가 있으면 삭제 불가합니다. (ADMIN)")
    @DeleteMapping("/{venueId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> deleteVenue(@PathVariable Long venueId) {
        venueAdminService.deleteVenue(venueId);
        return ApiResponse.ok();
    }
}
