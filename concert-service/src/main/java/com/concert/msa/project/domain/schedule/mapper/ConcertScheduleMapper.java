package com.concert.msa.project.domain.schedule.mapper;

import com.concert.msa.project.domain.schedule.dto.response.ConcertScheduleResponse;
import com.concert.msa.project.domain.schedule.entity.ConcertSchedule;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ConcertScheduleMapper {

    @Mapping(source = "id", target = "scheduleId")
    @Mapping(source = "concert.id", target = "concertId")
    ConcertScheduleResponse toResponse(ConcertSchedule schedule);
}
