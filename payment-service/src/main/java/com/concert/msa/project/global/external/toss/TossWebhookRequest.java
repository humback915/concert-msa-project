package com.concert.msa.project.global.external.toss;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TossWebhookRequest {

    String eventType;
    String createdAt;
    Data data;

    @Getter
    @NoArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class Data {
        String paymentKey;
        String orderId;
        String status;
    }
}