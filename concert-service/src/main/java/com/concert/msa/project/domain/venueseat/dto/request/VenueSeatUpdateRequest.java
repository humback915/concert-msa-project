package com.concert.msa.project.domain.venueseat.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class VenueSeatUpdateRequest {

    @NotBlank(message = "구역은 필수입니다.")
    String section;

    @NotBlank(message = "열은 필수입니다.")
    String seatRow;

    @NotBlank(message = "좌석 번호는 필수입니다.")
    String seatNumber;
}
