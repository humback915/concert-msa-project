package com.concert.msa.project.global.external.toss;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TossCancelRequest {

    String cancelReason;
    Long cancelAmount;
}
