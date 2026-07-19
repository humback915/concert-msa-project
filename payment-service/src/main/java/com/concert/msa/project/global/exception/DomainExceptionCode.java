package com.concert.msa.project.global.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
@FieldDefaults(level = lombok.AccessLevel.PRIVATE)
public enum DomainExceptionCode {
    // login
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),

    // payment
    NOT_FOUND_PAYMENT(HttpStatus.NOT_FOUND, "결제를 찾을 수 없습니다."),
    NOT_FOUND_REFUND(HttpStatus.NOT_FOUND, "환불 요청을 찾을 수 없습니다."),
    DUPLICATE_PAYMENT(HttpStatus.CONFLICT, "이미 처리된 결제입니다."),
    PAYMENT_AMOUNT_MISMATCH(HttpStatus.BAD_REQUEST, "결제 금액이 일치하지 않습니다."),
    PAYMENT_CONFIRM_FAILED(HttpStatus.BAD_GATEWAY, "결제 승인에 실패했습니다."),

    // refund
    REFUND_NOT_REQUESTED(HttpStatus.BAD_REQUEST, "환불 요청 상태가 아닙니다."),
    REFUND_AMOUNT_EXCEEDED(HttpStatus.BAD_REQUEST, "환불 금액이 결제 금액을 초과합니다."),
    REFUND_FAILED(HttpStatus.BAD_GATEWAY, "환불 처리에 실패했습니다."),

    // order
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "주문을 찾을 수 없습니다.");

    final HttpStatus status;
    final String message;
}
