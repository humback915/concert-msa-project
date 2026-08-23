# Coding Conventions

## Package Structure

모든 서비스에서 동일한 패키지 구조를 사용한다:

```
{service}/src/main/java/com/concert/msa/project/
├── domain/{domainName}/
│   ├── controller/      # {Entity}Controller, {Entity}AdminController
│   ├── service/         # {Entity}Service, {Entity}AdminService
│   ├── repository/      # Spring Data JPA repositories
│   ├── entity/          # JPA entities
│   ├── mapper/          # MapStruct mappers
│   └── dto/
│       ├── request/     # {Entity}CreateRequest, {Entity}UpdateRequest
│       └── response/    # {Entity}Response
└── global/
    ├── config/          # SecurityConfig, KafkaConsumerConfig, RedisConfig, SessionConfig
    ├── entity/          # BaseEntity (audit fields)
    ├── enums/           # Shared enums (UserRole, SeatStatus, etc.)
    ├── exception/       # GlobalExceptionHandler, DomainException, DomainExceptionCode
    ├── event/           # Kafka producers/consumers
    ├── external/        # Inter-service clients and their DTOs
    └── response/        # ApiResponse<T> wrapper
```

Admin과 User-facing 컨트롤러/서비스는 항상 분리한다 (e.g., `ConcertController` vs `ConcertAdminController`, `ConcertService` vs `ConcertAdminService`).

## Entity

- **상속**: 모든 엔티티는 `BaseEntity`를 상속 (`createdDate`, `updatedDate` 자동 관리)
- **Class-level Lombok**: `@Getter`, `@DynamicInsert`, `@DynamicUpdate`, `@NoArgsConstructor(access = AccessLevel.PROTECTED)`, `@FieldDefaults(level = AccessLevel.PRIVATE)`
- **@Setter**: 클래스 레벨 X → 변경 가능한 필드에만 **개별** `@Setter` 부여
- **Builder**: `@Builder`는 생성자에 부여 (클래스 레벨 X)
- **관계**: `fetch = FetchType.LAZY` 기본, 컬렉션은 `@BatchSize(size = 100)`
- **Enum 필드**: `@Enumerated(EnumType.STRING)`

```java
@Entity
@Getter
@DynamicInsert
@DynamicUpdate
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Example extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    Long immutableField;  // setter 없음

    @Setter
    @Column(nullable = false, length = 30)
    @Enumerated(EnumType.STRING)
    ExampleStatus status;  // 변경 가능한 필드

    @Builder
    public Example(Long immutableField, ExampleStatus status) {
        this.immutableField = immutableField;
        this.status = status;
    }
}
```

## DTO

### Request DTO
- `@Getter`, `@NoArgsConstructor`, `@FieldDefaults(level = AccessLevel.PRIVATE)`
- Jakarta Validation 어노테이션 사용 (`@NotBlank`, `@NotNull`, `@Size`, `@Email`, `@Pattern` 등)
- Builder 사용하지 않음

```java
@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ExampleCreateRequest {

    @NotBlank(message = "이름은 필수입니다.")
    String name;

    @NotNull(message = "상태는 필수입니다.")
    ExampleStatus status;
}
```

### Response DTO
- `@Getter`, `@Builder`, `@FieldDefaults(level = AccessLevel.PRIVATE)`
- Validation 어노테이션 없음

```java
@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ExampleResponse {

    Long exampleId;
    String name;
    ExampleStatus status;
}
```

### Naming Convention
- Create: `{Entity}CreateRequest`
- Update: `{Entity}UpdateRequest`
- Response: `{Entity}Response`
- 행위 기반: `{Action}Request` (e.g., `PaymentConfirmRequest`, `LoginRequest`)

## MapStruct Mapper

- `@Mapper(componentModel = "spring")`으로 Spring Bean 등록
- `@Mapping`으로 필드명 변환 (e.g., `source = "id", target = "exampleId"`)
- 중첩 경로 지원 (e.g., `source = "category.name", target = "categoryName"`)
- 복잡한 변환은 `default` 메서드 사용
- `lombok-mapstruct-binding:0.2.0` 의존성 필수

```java
@Mapper(componentModel = "spring")
public interface ExampleMapper {

    @Mapping(source = "id", target = "exampleId")
    @Mapping(source = "parent.name", target = "parentName")
    ExampleResponse toResponse(Example example);
}
```

## API Response

모든 엔드포인트는 `ApiResponse<T>` 래퍼를 반환한다:

```java
// 성공 (데이터 포함)
return ResponseEntity.ok(ApiResponse.ok(data));

// 성공 (데이터 없음)
return ResponseEntity.ok(ApiResponse.ok());

// 실패 — GlobalExceptionHandler에서 처리
return ApiResponse.fail(HttpStatus.NOT_FOUND, "NOT_FOUND_USER", "사용자를 찾을 수 없습니다.");
```

- `@JsonInclude(JsonInclude.Include.NON_NULL)` — null 필드는 JSON에서 제외
- Error는 nested record: `ApiResponse.Error(errorCode, errorMessage)`

## Exception Handling

### DomainException + DomainExceptionCode

각 서비스마다 고유한 `DomainExceptionCode` enum을 정의한다:

```java
@Getter
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public enum DomainExceptionCode {

    NOT_FOUND_EXAMPLE(HttpStatus.NOT_FOUND, "예제를 찾을 수 없습니다."),
    DUPLICATE_EXAMPLE(HttpStatus.CONFLICT, "이미 존재하는 예제입니다.");

    final HttpStatus status;
    final String message;
}
```

사용: `throw new DomainException(DomainExceptionCode.NOT_FOUND_EXAMPLE);`

### GlobalExceptionHandler

`@RestControllerAdvice`로 전역 예외 처리:
- `DomainException` → 비즈니스 예외 (warn 로그)
- `MethodArgumentNotValidException`, `BindException` → 검증 오류 (warn 로그)
- `AccessDeniedException` → 403 FORBIDDEN
- `AuthenticationException` → 401 UNAUTHORIZED
- `Exception` → 500 SERVER_ERROR (error 로그)

모두 `ResponseEntity<ApiResponse<Void>>`로 반환.

## Security

- Spring Security + Redis-backed HTTP Session (전 서비스 공유)
- `@EnableRedisHttpSession` (SessionConfig)
- Admin 엔드포인트: `@PreAuthorize("hasRole('ADMIN')")`
- CSRF: disabled, Form Login: disabled, HTTP Basic: disabled
- Session Policy: `IF_REQUIRED`
- Internal API (`/api/internal/**`): 인증 없이 접근 가능 (서비스 간 통신)
- Webhook (`/api/webhook/**`): 인증 없이 접근 가능

## Database

- Hibernate `ddl-auto: none` — 스키마는 `docker/init-{service}/01_init.sql`로 관리
- `open-in-view: false`
- Naming: `CamelCaseToUnderscoresNamingStrategy`
- MySQL Connector: `8.0.33`

## Web Server

Undertow 사용 (Tomcat 제외):

```gradle
implementation('org.springframework.boot:spring-boot-starter-web') {
    exclude group: 'org.springframework.boot', module: 'spring-boot-starter-tomcat'
}
implementation 'org.springframework.boot:spring-boot-starter-undertow'
```

## Monitoring

모든 서비스는 `/actuator/prometheus`에서 Prometheus 메트릭을 노출한다.

## Inter-Service Communication

- **RestClient** (order-service → concert-service): `global/config/RestClientConfig.java`에 Bean 등록, `global/external/client/` 아래 클라이언트 클래스.
- **OpenFeign** (payment-service → order-service, Toss): `@FeignClient` 인터페이스, `global/external/` 아래 배치.
- **Internal API**: 서비스 간 호출용 엔드포인트는 `/api/internal/*` 경로에 배치, SecurityConfig에서 `permitAll()` 처리.
- **External DTO**: 서비스 간 전달되는 DTO는 `global/external/dto/` 아래 배치.

## Kafka

- **Producer**: `global/event/` 패키지에 Publisher 클래스. 토픽명은 `public static final String` 상수로 정의.
- **Consumer**: `global/event/` 패키지에 Consumer 클래스. `@KafkaListener` + `@Transactional`.
- **이벤트 클래스**: `global/event/` 또는 `global/external/dto/` 아래 POJO.
- **수동 커밋**: `acknowledgment.acknowledge()` 호출 필수. try-catch에서 처리.
- **직렬화**: JSON 문자열 (`ObjectMapper`).

## 금지 사항

- `ddl-auto` 값을 `none` 이외로 변경 금지
- `spring-boot-starter-tomcat` 추가 금지 (Undertow 사용)
- `ApiResponse<T>` 래퍼 없이 직접 JSON 응답 반환 금지
- `GlobalExceptionHandler` 우회하여 컨트롤러에서 직접 예외 처리 금지
- `@Setter`를 Entity 클래스 레벨에 부여 금지 (필드 레벨만 허용)
- `FetchType.EAGER` 사용 금지
- `open-in-view: true` 변경 금지
- `@SpringBootTest`를 단위 테스트에 사용 금지
- Kafka 자동 커밋 사용 금지 (수동 커밋 유지)