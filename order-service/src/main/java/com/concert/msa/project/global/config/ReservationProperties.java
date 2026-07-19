package com.concert.msa.project.global.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "reservation")
public class ReservationProperties {

    private int holdMinutes = 5;

    private String expireKeyPrefix = "reservation:expire:";

    private int expireScheduleRate = 30000;
}
