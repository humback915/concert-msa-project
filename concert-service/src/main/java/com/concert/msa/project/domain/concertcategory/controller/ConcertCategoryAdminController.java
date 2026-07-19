package com.concert.msa.project.domain.concertcategory.controller;

import com.concert.msa.project.domain.concertcategory.dto.request.ConcertCategoryCreateRequest;
import com.concert.msa.project.domain.concertcategory.dto.request.ConcertCategoryUpdateRequest;
import com.concert.msa.project.domain.concertcategory.dto.response.ConcertCategoryResponse;
import com.concert.msa.project.domain.concertcategory.service.ConcertCategoryAdminService;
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
@RequestMapping("/api/concert-categories")
@PreAuthorize("hasRole('ADMIN')")
public class ConcertCategoryAdminController {

    private final ConcertCategoryAdminService concertCategoryAdminService;

    @Operation(summary = "카테고리 생성", description = "새로운 공연 카테고리를 생성합니다. (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ConcertCategoryResponse> createCategory(
            @Valid @RequestBody ConcertCategoryCreateRequest request) {
        return ApiResponse.ok(concertCategoryAdminService.createCategory(request));
    }

    @Operation(summary = "카테고리 수정", description = "카테고리명을 수정합니다. (ADMIN)")
    @PutMapping("/{categoryId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<ConcertCategoryResponse> updateCategory(@PathVariable Long categoryId,
            @Valid @RequestBody ConcertCategoryUpdateRequest request) {
        return ApiResponse.ok(concertCategoryAdminService.updateCategory(categoryId, request));
    }

    @Operation(summary = "카테고리 삭제", description = "카테고리를 삭제합니다. 하위 카테고리나 연결된 콘서트가 있으면 삭제 불가합니다. (ADMIN)")
    @DeleteMapping("/{categoryId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> deleteCategory(@PathVariable Long categoryId) {
        concertCategoryAdminService.deleteCategory(categoryId);
        return ApiResponse.ok();
    }
}
