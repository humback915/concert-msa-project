package com.concert.msa.project.domain.venue.service;

import com.concert.msa.project.domain.venue.dto.request.VenueCreateRequest;
import com.concert.msa.project.domain.venue.dto.request.VenueUpdateRequest;
import com.concert.msa.project.domain.venue.dto.response.VenueResponse;
import com.concert.msa.project.domain.venue.entity.Venue;
import com.concert.msa.project.domain.venue.mapper.VenueMapper;
import com.concert.msa.project.domain.venue.repository.VenueRepository;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VenueAdminService {

  // Repository
  private final VenueRepository venueRepository;

  // Mapper
  private final VenueMapper venueMapper;

  @Transactional
  public VenueResponse createVenue(VenueCreateRequest request) {
    Venue venue = Venue.builder()
        .name(request.getName())
        .build();
    return venueMapper.toResponse(venueRepository.save(venue));
  }

  @Transactional
  public VenueResponse updateVenue(Long venueId, VenueUpdateRequest request) {
    Venue venue = findVenue(venueId);

    venue.setName(request.getName());
    return venueMapper.toResponse(venue);
  }

  @Transactional
  public void deleteVenue(Long venueId) {
    Venue venue = findVenue(venueId);

    if (!venue.getConcerts().isEmpty()) {
      throw new DomainException(DomainExceptionCode.VENUE_HAS_CONCERTS);
    }
    venueRepository.delete(venue);
  }

  private Venue findVenue(Long venueId){
    return venueRepository.findById(venueId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_VENUE));
  }
}
