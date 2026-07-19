package com.concert.msa.project.global.external.toss;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "toss")
public class TossPaymentsProperties {

    private String clientKey;
    private String secretKey;
}
