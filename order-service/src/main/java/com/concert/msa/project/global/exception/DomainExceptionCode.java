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

    // order, orderItem
    NOT_FOUND_ORDER(HttpStatus.NOT_FOUND, "주문을 찾을 수 없습니다."),
    NOT_FOUND_ORDER_ITEM(HttpStatus.NOT_FOUND, "주문 항목을 찾을 수 없습니다."),
    ORDER_NOT_PENDING(HttpStatus.BAD_REQUEST, "결제 대기 상태의 주문이 아닙니다."),
    ORDER_NOT_COMPLETED(HttpStatus.BAD_REQUEST, "결제 완료 상태의 주문이 아닙니다."),
    ORDER_ITEM_NOT_ORDERED(HttpStatus.BAD_REQUEST, "주문됨 상태의 항목이 아닙니다."),
    ORDER_ITEM_NOT_CANCELLED(HttpStatus.BAD_REQUEST, "취소됨 상태의 항목이 아닙니다."),

    // reservation
    NOT_FOUND_RESERVATION(HttpStatus.NOT_FOUND, "예약을 찾을 수 없습니다."),
    RESERVATION_NOT_HOLDING(HttpStatus.BAD_REQUEST, "임시 홀드 상태의 예약이 아닙니다."),
    RESERVATION_EXPIRED(HttpStatus.BAD_REQUEST, "만료된 예약입니다."),

    // seat
    SEAT_HOLD_FAILED(HttpStatus.CONFLICT, "좌석 선점에 실패했습니다."),

    // coupon
    COUPON_NOT_FOUND(HttpStatus.NOT_FOUND, "쿠폰을 찾을 수 없습니다."),
    COUPON_NOT_ACTIVE(HttpStatus.BAD_REQUEST, "비활성화된 쿠폰입니다."),
    COUPON_EXPIRED(HttpStatus.BAD_REQUEST, "쿠폰 사용 기간이 아닙니다."),
    COUPON_USAGE_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "쿠폰 발급 수량이 초과되었습니다."),
    COUPON_MIN_ORDER_NOT_MET(HttpStatus.BAD_REQUEST, "최소 주문 금액을 충족하지 않습니다."),
    COUPON_ALREADY_USED(HttpStatus.BAD_REQUEST, "이미 사용된 쿠폰입니다."),
    COUPON_USER_NOT_FOUND(HttpStatus.NOT_FOUND, "발급된 쿠폰을 찾을 수 없습니다."),
    COUPON_ALREADY_ISSUED(HttpStatus.CONFLICT, "이미 발급받은 쿠폰입니다."),
    COUPON_INVALID_DATE(HttpStatus.BAD_REQUEST, "쿠폰 종료일이 시작일보다 앞설 수 없습니다.");

    final HttpStatus status;
    final String message;
}
