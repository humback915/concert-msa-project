package com.concert.msa.project.domain.concertcategory.controller;

import com.concert.msa.project.domain.concertcategory.dto.response.ConcertCategoryResponse;
import com.concert.msa.project.domain.concertcategory.service.ConcertCategoryService;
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
@RequestMapping("/api/concert-categories")
public class ConcertCategoryController {

    private final ConcertCategoryService concertCategoryService;

    @Operation(summary = "카테고리 목록 조회", description = "전체 공연 카테고리 목록을 조회합니다.")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<ConcertCategoryResponse>> getCategories() {
        return ApiResponse.ok(concertCategoryService.getCategories());
    }
}
