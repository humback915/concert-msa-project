package com.concert.msa.project.domain.schedule.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcertScheduleCreateRequest {

    @NotNull(message = "공연 일시는 필수입니다.")
    LocalDateTime performanceDate;

    @NotNull(message = "예매 시작 일시는 필수입니다.")
    LocalDateTime bookingStartDate;

    @NotNull(message = "예매 종료 일시는 필수입니다.")
    LocalDateTime bookingEndDate;

    @NotNull(message = "기본 좌석 가격은 필수입니다.")
    Long defaultPrice;
}
