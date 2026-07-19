package com.concert.msa.project.domain.venueseat.service;

import com.concert.msa.project.domain.venue.entity.Venue;
import com.concert.msa.project.domain.venue.repository.VenueRepository;
import com.concert.msa.project.domain.venueseat.dto.request.VenueSeatCreateRequest;
import com.concert.msa.project.domain.venueseat.dto.request.VenueSeatUpdateRequest;
import com.concert.msa.project.domain.venueseat.dto.response.VenueSeatResponse;
import com.concert.msa.project.domain.venueseat.entity.VenueSeat;
import com.concert.msa.project.domain.venueseat.mapper.VenueSeatMapper;
import com.concert.msa.project.domain.venueseat.repository.VenueSeatRepository;
import com.concert.msa.project.global.exception.DomainException;
import com.concert.msa.project.global.exception.DomainExceptionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class VenueSeatService {

    private final VenueSeatRepository venueSeatRepository;
    private final VenueRepository venueRepository;
    private final VenueSeatMapper venueSeatMapper;

    @Transactional(readOnly = true)
    public List<VenueSeatResponse> getVenueSeats(Long venueId) {
        Venue venue = findVenue(venueId);
        return venue.getVenueSeats().stream()
                .map(venueSeatMapper::toResponse)
                .toList();
    }

    @Transactional
    public VenueSeatResponse createVenueSeat(Long venueId, VenueSeatCreateRequest request) {
        Venue venue = findVenue(venueId);
        VenueSeat venueSeat = VenueSeat.builder()
                .venue(venue)
                .section(request.getSection())
                .seatRow(request.getSeatRow())
                .seatNumber(request.getSeatNumber())
                .build();
        return venueSeatMapper.toResponse(venueSeatRepository.save(venueSeat));
    }

    @Transactional
    public VenueSeatResponse updateVenueSeat(Long venueId, Long venueSeatId,
            VenueSeatUpdateRequest request) {
        findVenue(venueId);
        VenueSeat venueSeat = findVenueSeat(venueSeatId);
        venueSeat.setSection(request.getSection());
        venueSeat.setSeatRow(request.getSeatRow());
        venueSeat.setSeatNumber(request.getSeatNumber());
        return venueSeatMapper.toResponse(venueSeat);
    }

    @Transactional
    public void deleteVenueSeat(Long venueId, Long venueSeatId) {
        findVenue(venueId);
        VenueSeat venueSeat = findVenueSeat(venueSeatId);
        venueSeatRepository.delete(venueSeat);
    }

    private VenueSeat findVenueSeat(Long venueSeatId) {
        return venueSeatRepository.findById(venueSeatId)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_VENUE_SEAT));
    }

    private Venue findVenue(Long venueId) {
        return venueRepository.findById(venueId)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_VENUE));
    }
}
