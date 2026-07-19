package com.concert.msa.project.domain.concert.mapper;

import com.concert.msa.project.domain.concert.dto.response.ConcertResponse;
import com.concert.msa.project.domain.concert.entity.Concert;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ConcertMapper {

    @Mapping(source = "id", target = "concertId")
    @Mapping(source = "venue.id", target = "venueId")
    @Mapping(source = "category.id", target = "categoryId")
    @Mapping(source = "category.name", target = "categoryName")
    ConcertResponse toResponse(Concert concert);
}
