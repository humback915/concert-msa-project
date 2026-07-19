package com.concert.msa.project.global.event;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentResultEvent {

    public enum EventType {
        PAYMENT_COMPLETED,
        PAYMENT_FAILED
    }

    EventType eventType;
    Long paymentId;
    Long orderId;
    String paymentKey;
    String method;
}