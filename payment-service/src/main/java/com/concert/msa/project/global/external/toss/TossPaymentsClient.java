package com.concert.msa.project.global.external.toss;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@FeignClient(
        name = "toss-payments",
        url = "https://api.tosspayments.com",
        configuration = TossFeignConfig.class
)
public interface TossPaymentsClient {

    @PostMapping("/v1/payments/confirm")
    TossConfirmResponse confirmPayment(@RequestBody TossConfirmRequest request);

    @PostMapping("/v1/payments/{paymentKey}/cancel")
    TossCancelResponse cancelPayment(@PathVariable("paymentKey") String paymentKey, @RequestBody TossCancelRequest request);
}
