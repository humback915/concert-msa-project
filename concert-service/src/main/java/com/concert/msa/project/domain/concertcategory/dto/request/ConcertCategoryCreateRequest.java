package com.concert.msa.project.domain.concertcategory.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcertCategoryCreateRequest {

    @NotBlank(message = "카테고리명은 필수입니다.")
    String name;

    Long parentId;
}
