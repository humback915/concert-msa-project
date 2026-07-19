package com.concert.msa.project.global.external.toss;

import feign.RequestInterceptor;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;

@RequiredArgsConstructor
public class TossFeignConfig {

    private final TossPaymentsProperties properties;

    @Bean
    public RequestInterceptor tossAuthInterceptor() {
        return requestTemplate -> {
            String encoded = Base64.getEncoder()
                    .encodeToString((properties.getSecretKey() + ":").getBytes(StandardCharsets.UTF_8));
            requestTemplate.header("Authorization", "Basic " + encoded);
            requestTemplate.header("Content-Type", "application/json");
        };
    }
}