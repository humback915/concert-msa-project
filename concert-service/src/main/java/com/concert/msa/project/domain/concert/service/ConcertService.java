package com.concert.msa.project.domain.concert.service;

import com.concert.msa.project.domain.concert.dto.request.ConcertCreateRequest;
import com.concert.msa.project.domain.concert.dto.request.ConcertUpdateRequest;
import com.concert.msa.project.domain.concert.dto.response.ConcertResponse;
import com.concert.msa.project.domain.concert.entity.Concert;
import com.concert.msa.project.domain.concert.mapper.ConcertMapper;
import com.concert.msa.project.domain.concert.repository.ConcertRepository;
import com.concert.msa.project.domain.venue.entity.Venue;
import com.concert.msa.project.domain.venue.repository.VenueRepository;
import com.concert.msa.project.global.enums.ConcertStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConcertService {

    // Repository
    private final ConcertRepository concertRepository;

    // Mapper
    private final ConcertMapper concertMapper;

    @Transactional(readOnly = true)
    public List<ConcertResponse> getConcerts() {
        return concertRepository.findAllByStatus(ConcertStatus.OPEN).stream()
                .map(concertMapper::toResponse)
                .toList();
    }
}
