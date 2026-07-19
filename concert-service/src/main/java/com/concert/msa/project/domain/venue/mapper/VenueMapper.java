package com.concert.msa.project.domain.venue.mapper;

import com.concert.msa.project.domain.venue.dto.response.VenueResponse;
import com.concert.msa.project.domain.venue.entity.Venue;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface VenueMapper {

    @Mapping(source = "id", target = "venueId")
    VenueResponse toResponse(Venue venue);
}
