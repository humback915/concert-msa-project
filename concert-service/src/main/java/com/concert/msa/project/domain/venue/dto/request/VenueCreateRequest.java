package com.concert.msa.project.domain.venue.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class VenueCreateRequest {

    @NotBlank(message = "공연장명은 필수입니다.")
    String name;
}
