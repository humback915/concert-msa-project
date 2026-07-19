package com.concert.msa.project.domain.venueseat.dto.response;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class VenueSeatResponse {

    Long venueSeatId;
    Long venueId;
    String section;
    String seatRow;
    String seatNumber;
}
