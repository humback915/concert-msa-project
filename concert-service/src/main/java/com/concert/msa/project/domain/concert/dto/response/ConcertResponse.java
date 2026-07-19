package com.concert.msa.project.domain.concert.dto.response;

import com.concert.msa.project.global.enums.ConcertStatus;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcertResponse {

    Long concertId;
    Long venueId;
    String name;
    String description;
    ConcertStatus status;
    Long categoryId;
    String categoryName;
}
