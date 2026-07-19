package com.concert.msa.project.domain.order.controller;

import com.concert.msa.project.domain.order.dto.response.OrderInfoResponse;
import com.concert.msa.project.domain.order.service.OrderInternalService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/internal/orders")
public class OrderInternalController {

    private final OrderInternalService orderInternalService;

    @Operation(summary = "주문 정보 조회 (내부 API)", description = "결제 서비스에서 주문 금액 검증용으로 사용합니다.")
    @GetMapping("/{orderId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<OrderInfoResponse> getOrderInfo(@PathVariable Long orderId) {
        return ApiResponse.ok(orderInternalService.getOrderInfo(orderId));
    }

    @Operation(summary = "OrderItem 환불 요청 상태 변경 (내부 API)", description = "결제 서비스에서 환불 요청 시 OrderItem 상태를 REFUND_REQUESTED로 변경합니다.")
    @PatchMapping("/{orderId}/refund-request")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> updateOrderItemRefundRequested(@PathVariable Long orderId, @RequestParam(required = false) Long orderItemId) {
        orderInternalService.updateOrderItemRefundRequested(orderId, orderItemId);
        return ApiResponse.ok(null);
    }

    @Operation(summary = "OrderItem 환불 완료 상태 변경 (내부 API)", description = "결제 서비스에서 환불 승인 시 OrderItem 상태를 REFUNDED로 변경합니다.")
    @PatchMapping("/{orderId}/refunded")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Void> updateOrderItemRefunded(
            @PathVariable Long orderId,
            @RequestParam(required = false) Long orderItemId) {
        orderInternalService.updateOrderItemRefunded(orderId, orderItemId);
        return ApiResponse.ok(null);
    }
}
