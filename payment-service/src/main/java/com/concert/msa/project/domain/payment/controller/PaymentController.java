package com.concert.msa.project.domain.payment.controller;

import com.concert.msa.project.domain.payment.dto.request.PaymentConfirmRequest;
import com.concert.msa.project.domain.payment.dto.request.PaymentRefundRequest;
import com.concert.msa.project.domain.payment.dto.response.PaymentPrepareResponse;
import com.concert.msa.project.domain.payment.dto.response.PaymentRefundResponse;
import com.concert.msa.project.domain.payment.dto.response.PaymentResponse;
import com.concert.msa.project.domain.payment.service.PaymentRefundService;
import com.concert.msa.project.domain.payment.service.PaymentService;
import com.concert.msa.project.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentRefundService paymentRefundService;

    @Operation(summary = "결제 준비", description = "결제하기 버튼에서 동작 : 주문 검증 후 결제에 필요한 orderId와 금액을 반환합니다.")
    @PostMapping("/prepare/{orderId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PaymentPrepareResponse> preparePayment(@PathVariable Long orderId) {
        return ApiResponse.ok(paymentService.preparePayment(orderId));
    }

    @Operation(summary = "결제 승인", description = "토스페이먼츠 결제를 승인합니다.")
    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PaymentResponse> confirmPayment(@Valid @RequestBody PaymentConfirmRequest request) {
        return ApiResponse.ok(paymentService.confirmPayment(request));
    }

    @Operation(summary = "환불 요청", description = "결제에 대한 환불을 요청합니다.")
    @PostMapping("/refund")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PaymentRefundResponse> requestRefund(@Valid @RequestBody PaymentRefundRequest request) {
        return ApiResponse.ok(paymentRefundService.requestRefund(request.getPaymentId(), request));
    }
}
