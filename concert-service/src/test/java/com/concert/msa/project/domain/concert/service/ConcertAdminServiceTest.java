package com.concert.msa.project.domain.concert.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.concert.msa.project.domain.concert.dto.request.ConcertCreateRequest;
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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ConcertAdminServiceTest {

    @InjectMocks
    private ConcertAdminService concertAdminService;

    @Mock
    private ConcertRepository concertRepository;

    @Mock
    private VenueRepository venueRepository;

    @Mock
    private ConcertCategoryRepository concertCategoryRepository;

    @Mock
    private ConcertMapper concertMapper;

    private Venue testVenue;
    private ConcertCategory testCategory;
    private ConcertCreateRequest createRequest;

    @BeforeEach
    void setUp() {
        testVenue = Venue.builder()
                .name("올림픽공원")
                .build();
        ReflectionTestUtils.setField(testVenue, "id", 1L);

        testCategory = ConcertCategory.builder()
                .name("뮤지컬")
                .build();
        ReflectionTestUtils.setField(testCategory, "id", 1L);

        createRequest = new ConcertCreateRequest();
        ReflectionTestUtils.setField(createRequest, "venueId", 1L);
        ReflectionTestUtils.setField(createRequest, "name", "레미제라블");
        ReflectionTestUtils.setField(createRequest, "description", "뮤지컬 레미제라블");
        ReflectionTestUtils.setField(createRequest, "categoryId", 1L);
    }

    @Test
    @DisplayName("유효한 공연장과 카테고리로 콘서트를 생성하면 성공한다")
    void createConcert_should_succeed_when_validVenueAndCategory() {
        // Given
        Concert savedConcert = Concert.builder()
                .venue(testVenue)
                .name("레미제라블")
                .description("뮤지컬 레미제라블")
                .status(ConcertStatus.CLOSED)
                .category(testCategory)
                .build();
        ReflectionTestUtils.setField(savedConcert, "id", 1L);

        ConcertResponse expectedResponse = ConcertResponse.builder()
                .concertId(1L)
                .venueId(1L)
                .name("레미제라블")
                .description("뮤지컬 레미제라블")
                .status(ConcertStatus.CLOSED)
                .categoryId(1L)
                .categoryName("뮤지컬")
                .build();

        when(venueRepository.findById(1L)).thenReturn(Optional.of(testVenue));
        when(concertCategoryRepository.findById(1L)).thenReturn(Optional.of(testCategory));
        when(concertRepository.save(any(Concert.class))).thenReturn(savedConcert);
        when(concertMapper.toResponse(savedConcert)).thenReturn(expectedResponse);

        // When
        ConcertResponse result = concertAdminService.createConcert(createRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getConcertId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("레미제라블");
        assertThat(result.getStatus()).isEqualTo(ConcertStatus.CLOSED);
        assertThat(result.getCategoryName()).isEqualTo("뮤지컬");

        verify(venueRepository).findById(1L);
        verify(concertCategoryRepository).findById(1L);
        verify(concertRepository).save(any(Concert.class));
        verify(concertMapper).toResponse(savedConcert);
    }

    @Test
    @DisplayName("존재하지 않는 공연장 ID로 콘서트를 생성하면 NOT_FOUND_VENUE 예외가 발생한다")
    void createConcert_should_throwException_when_venueNotFound() {
        // Given
        ReflectionTestUtils.setField(createRequest, "venueId", 999L);

        when(venueRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        DomainException exception = assertThrows(DomainException.class, () -> {
            concertAdminService.createConcert(createRequest);
        });

        assertThat(exception.getCode()).isEqualTo("NOT_FOUND_VENUE");

        verify(venueRepository).findById(999L);
        verify(concertRepository, never()).save(any(Concert.class));
    }

    @Test
    @DisplayName("카테고리 없이 콘서트를 생성하면 카테고리가 null인 콘서트가 생성된다")
    void createConcert_should_succeed_when_noCategoryProvided() {
        // Given
        ReflectionTestUtils.setField(createRequest, "categoryId", null);

        Concert savedConcert = Concert.builder()
                .venue(testVenue)
                .name("레미제라블")
                .description("뮤지컬 레미제라블")
                .status(ConcertStatus.CLOSED)
                .category(null)
                .build();
        ReflectionTestUtils.setField(savedConcert, "id", 1L);

        ConcertResponse expectedResponse = ConcertResponse.builder()
                .concertId(1L)
                .venueId(1L)
                .name("레미제라블")
                .description("뮤지컬 레미제라블")
                .status(ConcertStatus.CLOSED)
                .categoryId(null)
                .categoryName(null)
                .build();

        when(venueRepository.findById(1L)).thenReturn(Optional.of(testVenue));
        when(concertRepository.save(any(Concert.class))).thenReturn(savedConcert);
        when(concertMapper.toResponse(savedConcert)).thenReturn(expectedResponse);

        // When
        ConcertResponse result = concertAdminService.createConcert(createRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getCategoryId()).isNull();
        assertThat(result.getCategoryName()).isNull();

        verify(venueRepository).findById(1L);
        verify(concertCategoryRepository, never()).findById(any());
        verify(concertRepository).save(any(Concert.class));
    }
}
