package com.concert.msa.project.domain.order.controller;

import com.concert.msa.project.domain.order.dto.request.OrderCancelRequest;
import com.concert.msa.project.domain.order.dto.request.OrderCreateRequest;
import com.concert.msa.project.domain.order.dto.request.OrderRefundRequest;
import com.concert.msa.project.domain.order.dto.response.OrderResponse;
import com.concert.msa.project.domain.order.service.OrderService;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "주문 생성", description = "예약 기반으로 주문을 생성합니다. 상태는 PENDING_PAYMENT입니다.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderResponse> createOrder(@Valid @RequestBody OrderCreateRequest request,
            HttpServletRequest httpRequest) {
        Long userId = getUserId(httpRequest);
        return ApiResponse.ok(orderService.createOrder(userId, request));
    }

    @Operation(summary = "최근 주문 내역 조회", description = "최근 1년간의 주문 내역을 페이징으로 조회합니다.")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<Page<OrderResponse>> getRecentOrders(
            HttpServletRequest httpRequest,
            @PageableDefault(size = 10, sort = "createdDate") Pageable pageable) {
        Long userId = getUserId(httpRequest);
        return ApiResponse.ok(orderService.getRecentOrders(userId, pageable));
    }

    @Operation(summary = "취소 요청", description = "결제 완료된 주문의 항목에 대해 취소를 요청합니다.")
    @PostMapping("/{orderId}/cancel-request")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<OrderResponse> cancelRequest(
            @PathVariable Long orderId,
            @Valid @RequestBody OrderCancelRequest request) {
        return ApiResponse.ok(orderService.cancelRequest(orderId, request));
    }

    @Operation(summary = "환불 요청", description = "취소 승인된 주문 항목에 대해 환불을 요청합니다.")
    @PostMapping("/{orderId}/refund-request")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<OrderResponse> refundRequest(
            @PathVariable Long orderId,
            @Valid @RequestBody OrderRefundRequest request) {
        return ApiResponse.ok(orderService.refundRequest(orderId, request));
    }

    private Long getUserId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            throw new DomainException(DomainExceptionCode.UNAUTHORIZED);
        }
        return (Long) session.getAttribute("userId");
    }
}
