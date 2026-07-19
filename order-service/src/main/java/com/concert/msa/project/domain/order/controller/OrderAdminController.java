package com.concert.msa.project.domain.order.controller;

import com.concert.msa.project.domain.order.dto.request.OrderCancelRequest;
import com.concert.msa.project.domain.order.dto.request.OrderRefundRequest;
import com.concert.msa.project.domain.order.dto.response.OrderResponse;
import com.concert.msa.project.domain.order.service.OrderAdminService;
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
@RequestMapping("/api/orders")
@PreAuthorize("hasRole('ADMIN')")
public class OrderAdminController {

    private final OrderAdminService orderAdminService;

    @Operation(summary = "취소 승인", description = "취소 요청된 주문 항목을 승인합니다.")
    @PostMapping("/{orderId}/cancel-approve")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<OrderResponse> cancelApprove(
            @PathVariable Long orderId,
            @Valid @RequestBody OrderCancelRequest request) {
        return ApiResponse.ok(orderAdminService.cancelApprove(orderId, request));
    }

    @Operation(summary = "환불 승인", description = "환불 요청된 주문 항목을 승인합니다.")
    @PostMapping("/{orderId}/refund-approve")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<OrderResponse> refundApprove(
            @PathVariable Long orderId,
            @Valid @RequestBody OrderRefundRequest request) {
        return ApiResponse.ok(orderAdminService.refundApprove(orderId, request));
    }
}
