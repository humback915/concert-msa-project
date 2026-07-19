package com.concert.msa.project.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient restClient(ServiceUrlProperties serviceUrlProperties) {
        return RestClient.builder()
                .baseUrl(serviceUrlProperties.getConcertUrl())
                .build();
    }
}