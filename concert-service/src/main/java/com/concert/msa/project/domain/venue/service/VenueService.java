package com.concert.msa.project.domain.venue.service;

import com.concert.msa.project.domain.venue.dto.request.VenueCreateRequest;
import com.concert.msa.project.domain.venue.dto.request.VenueUpdateRequest;
import com.concert.msa.project.domain.venue.dto.response.VenueResponse;
import com.concert.msa.project.domain.venue.entity.Venue;
import com.concert.msa.project.domain.venue.mapper.VenueMapper;
import com.concert.msa.project.domain.venue.repository.VenueRepository;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VenueService {

    // Repository
    private final VenueRepository venueRepository;

    // Mapper
    private final VenueMapper venueMapper;

    @Transactional(readOnly = true)
    public List<VenueResponse> getVenues() {
        return venueRepository.findAll().stream()
                .map(venueMapper::toResponse)
                .toList();
    }
}
