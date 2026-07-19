package com.concert.msa.project.domain.concert.dto.request;

import com.concert.msa.project.global.enums.ConcertStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcertUpdateRequest {

    @NotBlank(message = "콘서트명은 필수입니다.")
    String name;

    String description;

    @NotNull(message = "상태는 필수입니다. (OPEN, CLOSED)")
    ConcertStatus status;

    Long categoryId;
}
