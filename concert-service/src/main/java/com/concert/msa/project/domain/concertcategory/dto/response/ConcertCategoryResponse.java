package com.concert.msa.project.domain.concertcategory.dto.response;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcertCategoryResponse {

    Long categoryId;
    String name;
    Long parentId;
    String parentName;
}
