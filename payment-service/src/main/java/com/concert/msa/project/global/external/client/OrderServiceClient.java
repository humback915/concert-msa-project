package com.concert.msa.project.global.external.client;

import com.concert.msa.project.global.external.dto.OrderInfoResponse;
import com.concert.msa.project.global.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "order-service", url = "${service.order-url}")
public interface OrderServiceClient {

    @GetMapping("/api/internal/orders/{orderId}")
    ApiResponse<OrderInfoResponse> getOrderInfo(@PathVariable Long orderId);

    @PatchMapping("/api/internal/orders/{orderId}/refund-request")
    ApiResponse<Void> updateOrderItemRefundRequested(@PathVariable Long orderId, @RequestParam(required = false) Long orderItemId);

    @PatchMapping("/api/internal/orders/{orderId}/refunded")
    ApiResponse<Void> updateOrderItemRefunded(@PathVariable Long orderId, @RequestParam(required = false) Long orderItemId);
}
