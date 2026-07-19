package com.concert.msa.project.domain.payment.controller;

import com.concert.msa.project.domain.payment.dto.request.RefundApproveRequest;
import com.concert.msa.project.domain.payment.dto.response.PaymentRefundResponse;
import com.concert.msa.project.domain.payment.service.PaymentAdminService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/payments")
@PreAuthorize("hasRole('ADMIN')")
public class PaymentAdminController {

    private final PaymentAdminService paymentAdminService;

    @Operation(summary = "환불 승인", description = "관리자가 환불 요청을 승인합니다.")
    @PostMapping("/refund/approve")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PaymentRefundResponse> approveRefund(@Valid @RequestBody RefundApproveRequest request) {
        return ApiResponse.ok(paymentAdminService.approveRefund(request.getPaymentId(), request.getRefundId()));
    }
}