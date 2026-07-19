# ConcertAdminServiceTest - 테스트 케이스 정리

## 테스트 대상

- **클래스**: `ConcertAdminService`
- **메서드**: `createConcert(ConcertCreateRequest)`
- **테스트 방식**: Mockito 단위 테스트 (`@ExtendWith(MockitoExtension.class)`)

## Mock 의존성

| Mock 객체 | 역할 |
|-----------|------|
| `ConcertRepository` | 콘서트 저장 |
| `VenueRepository` | 공연장 조회 |
| `ConcertCategoryRepository` | 카테고리 조회 |
| `ConcertMapper` | Entity → Response 변환 |

## 테스트 케이스

### 1. 성공 - 유효한 공연장과 카테고리로 콘서트 생성

| 항목 | 내용 |
|------|------|
| **메서드명** | `createConcert_should_succeed_when_validVenueAndCategory` |
| **시나리오** | 존재하는 공연장(id=1)과 카테고리(id=1)로 콘서트 생성 요청 |
| **Given** | venueId=1 (올림픽공원), categoryId=1 (뮤지컬), name="레미제라블" |
| **When** | `createConcert(request)` 호출 |
| **Then** | ConcertResponse 반환, concertId=1, status=CLOSED, categoryName="뮤지컬" |
| **검증** | venueRepository.findById, concertCategoryRepository.findById, concertRepository.save, concertMapper.toResponse 호출 확인 |

### 2. 실패 - 존재하지 않는 공연장

| 항목 | 내용 |
|------|------|
| **메서드명** | `createConcert_should_throwException_when_venueNotFound` |
| **시나리오** | 존재하지 않는 공연장 ID(999)로 콘서트 생성 시도 |
| **Given** | venueId=999 (존재하지 않음) |
| **When** | `createConcert(request)` 호출 |
| **Then** | `DomainException` 발생, code="NOT_FOUND_VENUE" |
| **검증** | venueRepository.findById 호출됨, concertRepository.save 호출되지 않음 |

### 3. 성공 - 카테고리 없이 콘서트 생성

| 항목 | 내용 |
|------|------|
| **메서드명** | `createConcert_should_succeed_when_noCategoryProvided` |
| **시나리오** | categoryId를 null로 설정하여 카테고리 없이 콘서트 생성 |
| **Given** | venueId=1, categoryId=null |
| **When** | `createConcert(request)` 호출 |
| **Then** | ConcertResponse 반환, categoryId=null, categoryName=null |
| **검증** | concertCategoryRepository.findById 호출되지 않음, concertRepository.save 호출됨 |
