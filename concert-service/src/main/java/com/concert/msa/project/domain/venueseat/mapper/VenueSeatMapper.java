package com.concert.msa.project.domain.venueseat.mapper;

import com.concert.msa.project.domain.venueseat.dto.response.VenueSeatResponse;
import com.concert.msa.project.domain.venueseat.entity.VenueSeat;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface VenueSeatMapper {

    @Mapping(source = "id", target = "venueSeatId")
    @Mapping(source = "venue.id", target = "venueId")
    VenueSeatResponse toResponse(VenueSeat venueSeat);
}
