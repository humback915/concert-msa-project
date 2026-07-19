package com.concert.msa.project.domain.schedule.dto.response;

import com.concert.msa.project.global.enums.ScheduleStatus;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcertScheduleResponse {

    Long scheduleId;
    Long concertId;
    LocalDateTime performanceDate;
    LocalDateTime bookingStartDate;
    LocalDateTime bookingEndDate;
    ScheduleStatus status;
}
