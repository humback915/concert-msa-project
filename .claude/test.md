# Test Guide

## 실행 명령어

```bash
# 전체 테스트
./gradlew test

# 서비스별 테스트
./gradlew :concert-service:test
./gradlew :order-service:test
./gradlew :payment-service:test
./gradlew :user-service:test

# 단일 테스트 클래스
./gradlew :concert-service:test --tests "com.concert.msa.project.domain.concert.service.ConcertAdminServiceTest"

# 단일 테스트 메서드
./gradlew :payment-service:test --tests "com.concert.msa.project.domain.payment.service.PaymentServiceTest.PreparePayment"
```

## Framework & Libraries

- **JUnit 5** (Jupiter) — `spring-boot-starter-test`에 포함
- **Mockito 5.x** — 모킹 프레임워크
- **AssertJ 3.25.x** — 플루언트 단언
- **Spring Test** — `ReflectionTestUtils` 등 유틸리티

통합 테스트 없음 — 순수 단위 테스트만 작성.

## Test Pattern

### Class Structure

```java
@ExtendWith(MockitoExtension.class)
class ExampleServiceTest {

    @InjectMocks
    private ExampleService exampleService;

    @Mock
    private ExampleRepository exampleRepository;

    @Mock
    private ExampleMapper exampleMapper;

    private Example testEntity;

    @BeforeEach
    void setUp() {
        testEntity = Example.builder()
                .name("테스트")
                .status(ExampleStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(testEntity, "id", 1L);
    }
}
```

### BDD-Style Organization

`@Nested` + `@DisplayName`으로 메서드별 그룹핑:

```java
@Nested
@DisplayName("예제 생성 (createExample)")
class CreateExample {

    @Test
    @DisplayName("유효한 데이터로 예제를 생성하면 성공한다")
    void createExample_should_succeed_when_validData() {
        // Given
        when(exampleRepository.save(any())).thenReturn(testEntity);

        // When
        ExampleResponse result = exampleService.createExample(createRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getExampleId()).isEqualTo(1L);
        verify(exampleRepository).save(any(Example.class));
    }
}
```

### Naming Convention

- 메서드명 (영어): `{method}_should_{expected}_when_{condition}`
- `@DisplayName` (한국어): 사용자 친화적 설명

### Exception Test

```java
@Test
@DisplayName("존재하지 않는 ID로 조회하면 DomainException이 발생한다")
void findExample_should_throwException_when_notFound() {
    when(exampleRepository.findById(999L)).thenReturn(Optional.empty());

    DomainException exception = assertThrows(DomainException.class, () -> {
        exampleService.findExample(999L);
    });

    assertThat(exception.getCode()).isEqualTo("NOT_FOUND_EXAMPLE");
    verify(exampleRepository, never()).save(any());
}
```

### Key Patterns

- `ReflectionTestUtils.setField()` — private 필드 (특히 `id`) 설정에 사용
- `@ExtendWith(MockitoExtension.class)` — `@SpringBootTest` 사용하지 않음
- Given-When-Then 구조 엄수
- `verify()`로 mock 상호작용 검증

## 기존 Test Coverage

| Service | Test Files | Coverage |
|---------|-----------|----------|
| payment-service | `PaymentServiceTest`, `PaymentAdminServiceTest`, `PaymentRefundServiceTest`, `PaymentResultConsumerTest` | Service 레이어 주요 기능 |
| concert-service | `ConcertAdminServiceTest` | Admin 서비스만 |
| order-service | `OrderAdminServiceTest` | Admin 서비스만 |
| user-service | (없음) | 테스트 없음 |

### Test File Locations

```
payment-service/src/test/java/com/concert/msa/project/
├── domain/payment/service/
│   ├── PaymentServiceTest.java
│   ├── PaymentAdminServiceTest.java
│   └── PaymentRefundServiceTest.java
└── global/event/
    └── PaymentResultConsumerTest.java

concert-service/src/test/java/com/concert/msa/project/
└── domain/concert/service/
    └── ConcertAdminServiceTest.java

order-service/src/test/java/com/concert/msa/project/
└── domain/order/service/
    └── OrderAdminServiceTest.java
```