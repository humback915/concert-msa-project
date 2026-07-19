package com.concert.msa.project.domain.concert.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcertCreateRequest {

    @NotNull(message = "공연장 ID는 필수입니다.")
    Long venueId;

    @NotBlank(message = "콘서트명은 필수입니다.")
    String name;

    String description;

    Long categoryId;
}
