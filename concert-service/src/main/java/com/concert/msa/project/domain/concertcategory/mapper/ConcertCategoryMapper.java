package com.concert.msa.project.domain.concertcategory.mapper;

import com.concert.msa.project.domain.concert.entity.ConcertCategory;
import com.concert.msa.project.domain.concertcategory.dto.response.ConcertCategoryResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ConcertCategoryMapper {

    @Mapping(source = "id", target = "categoryId")
    @Mapping(source = "parent.id", target = "parentId")
    @Mapping(source = "parent.name", target = "parentName")
    ConcertCategoryResponse toResponse(ConcertCategory category);
}
