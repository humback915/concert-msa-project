package com.concert.msa.project.domain.concert.service;

import com.concert.msa.project.domain.concert.dto.request.ConcertCreateRequest;
import com.concert.msa.project.domain.concert.dto.request.ConcertUpdateRequest;
import com.concert.msa.project.domain.concert.dto.response.ConcertResponse;
import com.concert.msa.project.domain.concert.entity.Concert;
import com.concert.msa.project.domain.concert.entity.ConcertCategory;
import com.concert.msa.project.domain.concert.mapper.ConcertMapper;
import com.concert.msa.project.domain.concert.repository.ConcertRepository;
import com.concert.msa.project.domain.concertcategory.repository.ConcertCategoryRepository;
import com.concert.msa.project.domain.venue.entity.Venue;
import com.concert.msa.project.domain.venue.repository.VenueRepository;
import com.concert.msa.project.global.enums.ConcertStatus;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConcertAdminService {

    // Repository
    private final ConcertRepository concertRepository;
    private final VenueRepository venueRepository;
    private final ConcertCategoryRepository concertCategoryRepository;

    // Mapper
    private final ConcertMapper concertMapper;

    @Transactional
    public ConcertResponse createConcert(ConcertCreateRequest request) {
      Venue venue = venueRepository.findById(request.getVenueId())
          .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_VENUE));

      ConcertCategory category = findCategoryIfPresent(request.getCategoryId());

      Concert concert = Concert.builder()
          .venue(venue)
          .name(request.getName())
          .description(request.getDescription())
          .status(ConcertStatus.CLOSED)
          .category(category)
          .build();
      return concertMapper.toResponse(concertRepository.save(concert));
    }

    @Transactional
    public ConcertResponse updateConcert(Long concertId, ConcertUpdateRequest request) {
      Concert concert = findConcert(concertId);

      concert.setName(request.getName());
      concert.setDescription(request.getDescription());
      concert.setStatus(request.getStatus());
      concert.setCategory(findCategoryIfPresent(request.getCategoryId()));

      return concertMapper.toResponse(concert);
    }

    @Transactional
    public void deleteConcert(Long concertId) {
      Concert concert = findConcert(concertId);

      if (!concert.getSchedules().isEmpty()) {
        throw new DomainException(DomainExceptionCode.CONCERT_HAS_SCHEDULES);
      }

      concertRepository.delete(concert);
    }

    private Concert findConcert(Long concertId) {
      return concertRepository.findById(concertId)
          .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CONCERT));
    }

    private ConcertCategory findCategoryIfPresent(Long categoryId) {
      if (categoryId == null) {
        return null;
      }
      return concertCategoryRepository.findById(categoryId)
          .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CATEGORY));
    }
}
