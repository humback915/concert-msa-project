package com.concert.msa.project.domain.concert.controller;

import com.concert.msa.project.domain.concert.dto.request.ConcertCreateRequest;
import com.concert.msa.project.domain.concert.dto.request.ConcertUpdateRequest;
import com.concert.msa.project.domain.concert.dto.response.ConcertResponse;
import com.concert.msa.project.domain.concert.service.ConcertAdminService;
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
@RequestMapping("/api/concerts")
@PreAuthorize("hasRole('ADMIN')")
public class ConcertAdminController {

    private final ConcertAdminService concertAdminService;

    @Operation(summary = "콘서트 생성", description = "새로운 콘서트를 생성합니다. (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ConcertResponse> createConcert(@Valid @RequestBody ConcertCreateRequest request) {
        return ApiResponse.ok(concertAdminService.createConcert(request));
    }

    @Operation(summary = "콘서트 수정", description = "콘서트 정보를 수정합니다. (ADMIN)")
    @PutMapping("/{concertId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<ConcertResponse> updateConcert(@PathVariable Long concertId,
            @Valid @RequestBody ConcertUpdateRequest request) {
        return ApiResponse.ok(concertAdminService.updateConcert(concertId, request));
    }

    @Operation(summary = "콘서트 삭제", description = "콘서트를 삭제합니다. 연결된 회차가 있으면 삭제 불가합니다. (ADMIN)")
    @DeleteMapping("/{concertId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> deleteConcert(@PathVariable Long concertId) {
        concertAdminService.deleteConcert(concertId);
        return ApiResponse.ok();
    }
}
