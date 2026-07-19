# 08. 검증, Lombok, Builder, MapStruct

---

## 1. 데이터 검증 (Validation): 안전한 데이터의 첫걸음 ✅

데이터 검증은 클라이언트로부터 들어온 데이터가 비즈니스 규칙에 맞는지 확인하여, 애플리케이션의 **데이터 무결성과 안정성**을 지키는 과정이다. Spring은 이를 API의 가장 앞단인 **Controller 계층**에서 처리한다.

검증 없이 입력값을 그대로 신뢰하면:
- **DB 무결성 훼손**: 이메일 필드에 일반 문자열, 나이 필드에 음수 저장
- **NPE 발생**: 예상치 못한 `null` 값으로 시스템 깊숙이서 오류 발생
- **보안 취약점**: 악의적인 입력값이 필터링 없이 처리됨

### Jakarta Bean Validation

Spring Validation은 **Jakarta Bean Validation** 표준을 기반으로 하며, **Hibernate Validator**가 구현체다.

```groovy
// build.gradle
implementation 'org.springframework.boot:spring-boot-starter-validation'
```

### 주요 어노테이션

**Null / 공백 검증**

| 어노테이션 | `null` | `""` (빈 문자열) | `" "` (공백) | 사용 대상 |
|---|---|---|---|---|
| `@NotNull` | 불허 | 허용 | 허용 | 모든 타입 |
| `@NotEmpty` | 불허 | 불허 | 허용 | String, Collection 등 |
| `@NotBlank` | 불허 | 불허 | 불허 | String 전용 |

> **Best Practice**: 사용자 이름, 제목처럼 의미 있는 문자열 입력에는 `@NotBlank`를 사용하는 것이 가장 안전하다.

**크기 및 범위 검증**

```java
@Size(min = 8, max = 20)        // 문자열 길이, 컬렉션 크기
@Min(0) / @Max(100)             // 숫자 최솟값/최댓값
@Positive                       // 양수만 허용 (0 불허)
@PositiveOrZero                 // 0 또는 양수 허용
```

**형식 검증**

```java
@Email                          // 이메일 형식
@Pattern(regexp = "^010-\\d{4}-\\d{4}$")   // 정규식 직접 정의
```

**시간 검증**

```java
@Future / @FutureOrPresent      // 미래 날짜/시간
@Past / @PastOrPresent          // 과거 날짜/시간
```

### Controller에서 적용: `@Valid`

```java
// Request DTO에 규칙 선언
@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserRequest {

    @NotBlank(message = "이름은 필수이며 공백일 수 없습니다.")
    @Size(min = 2, max = 50)
    String username;

    @NotBlank
    @Email(message = "유효한 이메일 형식이 아닙니다.")
    String email;

    @NotBlank
    @Size(min = 8, max = 20)
    String password;
}
```

```java
// Controller에서 @Valid로 검증 실행
@PostMapping
@ResponseStatus(HttpStatus.CREATED)
public ApiResponse<UserResponse> create(@Valid @RequestBody UserRequest request) {
    return ApiResponse.ok(userService.save(request));
}
```

검증 실패 시 Spring이 자동으로 `MethodArgumentNotValidException`을 발생시키고, `GlobalExceptionHandler`가 이를 잡아 `400 Bad Request`로 응답한다.

### `@Valid` vs `@Validated`

| | `@Valid` | `@Validated` |
|---|---|---|
| 출처 | Jakarta 표준 | Spring 전용 |
| 중첩 객체 검증 | `@Valid`를 필드에도 붙여야 함 | 동일 |
| **검증 그룹(Groups)** | 미지원 | **지원** |
| 사용 위치 | 메서드 파라미터 | 클래스, 메서드 파라미터 |

> **검증 그룹**: 생성/수정 등 상황에 따라 다른 검증 규칙을 적용해야 할 때 `@Validated(CreateGroup.class)`처럼 그룹을 지정할 수 있다.

#### 검증 그룹(Validation Groups) 실제 코드

"생성 시에는 `password` 필수, 수정 시에는 `password` 불필요" 같은 상황에서 사용한다.

```java
// 1. 그룹 마커 인터페이스 정의 (내용 없는 마커)
public interface OnCreate {}
public interface OnUpdate {}
```

```java
// 2. DTO 필드에 그룹 지정
@Getter
public class UserRequest {

    @NotBlank(groups = {OnCreate.class, OnUpdate.class})  // 생성/수정 모두 필수
    String username;

    @NotBlank(groups = OnCreate.class)  // 생성 시에만 필수
    @Email(groups = OnCreate.class)
    String email;

    @NotBlank(groups = OnCreate.class)  // 생성 시에만 필수 (수정 시 생략 가능)
    @Size(min = 8, groups = OnCreate.class)
    String password;
}
```

```java
// 3. Controller에서 @Validated + 그룹 지정
@PostMapping
public ApiResponse<UserResponse> create(
    @Validated(OnCreate.class) @RequestBody UserRequest request) { ... }

@PutMapping("/{id}")
public ApiResponse<UserResponse> update(
    @Validated(OnUpdate.class) @RequestBody UserRequest request) { ... }
```

> **`@Valid` vs `@Validated` 선택 기준**: 검증 그룹이 필요하면 반드시 `@Validated`를 사용. 단순 검증은 `@Valid`로 충분하다.

---

## 2. Lombok: 보일러플레이트 코드를 지우는 마법 🪄

Lombok은 `Getter`, `Setter`, 생성자, `toString()` 등 반복적인 코드를 **어노테이션 하나로 자동 생성**해주는 라이브러리다.

```java
// Before Lombok
public class ProductDto {
    private String name;
    private BigDecimal price;

    public ProductDto(String name, BigDecimal price) { ... }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
}

// After Lombok
@Getter
@RequiredArgsConstructor
public class ProductDto {
    private final String name;
    private final BigDecimal price;
}
```

### 주요 어노테이션

**`@Getter` / `@Setter`**
- 모든 필드의 getter/setter 자동 생성
- **Best Practice**: `@Setter`는 불변성을 해치므로 사용 지양. 생성자나 빌더로 초기값 설정 권장

**생성자 어노테이션**

| 어노테이션 | 생성되는 생성자 | 주요 사용처 |
|---|---|---|
| `@NoArgsConstructor` | 기본 생성자 (파라미터 없음) | JPA Entity (필수), JSON 역직렬화 |
| `@RequiredArgsConstructor` | `final` / `@NonNull` 필드만 | Spring DI (생성자 주입) |
| `@AllArgsConstructor` | 모든 필드 | 테스트, DTO 생성 |

```java
@Service
@RequiredArgsConstructor  // final 필드 생성자 자동 생성 → DI와 완벽한 조합
public class ProductService {
    private final ProductRepository productRepository;
}
```

**`@ToString` & `@EqualsAndHashCode`**
- `@ToString`: 양방향 연관관계에서 **순환 참조** 위험 → `@ToString.Exclude`로 특정 필드 제외
- `@EqualsAndHashCode`: JPA 엔티티에서 모든 필드 비교 시 성능 저하 위험 → `id`만 비교하도록 제한 권장

#### ⚠️ `@ToString` 순환 참조 — StackOverflowError

JPA의 양방향 연관관계(`@OneToMany` ↔ `@ManyToOne`)에서 양쪽 엔티티 모두 `@ToString`이 있으면 무한 재귀가 발생한다.

**문제 발생 과정**

```java
@Entity
@ToString  // ← 문제
public class Order {
    @ManyToOne
    private User user;   // user.toString() 호출
}

@Entity
@ToString  // ← 문제
public class User {
    @OneToMany(mappedBy = "user")
    private List<Order> orders;  // order.toString() 호출 → 다시 user.toString() → 무한반복
}
```

```
Order.toString()
  └─ user.toString()        // User.toString() 호출
       └─ orders.toString() // Order.toString() 호출
            └─ user.toString() // 또 User.toString() 호출
                 └─ ...
                      └─ StackOverflowError 💥
```

**무엇이 문제인가?**
- `log.info("order: {}", order)` 처럼 **로그를 찍는 순간** 스택이 폭발한다.
- 디버거로 객체를 **inspect하는 순간**도 동일하게 터진다.
- `StackOverflowError`는 `Error`이므로 `@ControllerAdvice`에서 잡기 어렵고, **서버 전체가 응답 불능** 상태가 될 수 있다.
- 런타임에만 발생하므로 **컴파일 시점에 절대 감지 불가**하다.

**해결 방법**

```java
@Entity
@ToString
public class Order {
    @ManyToOne
    @ToString.Exclude   // ✅ 연관 엔티티 방향 중 한 쪽을 제외
    private User user;
}

// 또는 처음부터 @ToString 자체를 붙이지 않는다 (가장 안전)
// 필요한 경우 직접 필드를 나열
@ToString(of = {"id", "totalPrice", "status"})  // 원시 타입 필드만 명시
public class Order { ... }
```

#### ⚠️ `@EqualsAndHashCode` JPA 엔티티에서의 위험

```java
@Entity
@EqualsAndHashCode  // ❌ 기본값: 모든 필드로 비교
public class Product {
    private Long id;
    private String name;
    private BigDecimal price;
    @ManyToOne
    private Category category;  // category를 비교할 때 category.hashCode() 호출 → 연쇄 문제
}
```

**문제점**
1. **LazyLoading 강제 실행**: `equals()`/`hashCode()` 호출 시 LAZY 연관 엔티티까지 모두 로딩해 N+1 쿼리 발생
2. **HashSet/HashMap 오작동**: `save()` 전(id=null)과 후(id=1L)에 `hashCode`가 달라져 컬렉션에서 찾을 수 없게 됨
3. **순환 참조**: 양방향 연관관계 시 `@ToString`과 동일한 무한 재귀 위험

**권장 방법**

```java
@Entity
@EqualsAndHashCode(of = "id")   // ✅ id만으로 비교 (null-safe하게 동작)
public class Product {
    @Id @GeneratedValue
    private Long id;
    // ...
}
```

**`@Builder`**: 빌더 패턴 자동 생성 → 4절에서 상세 설명

**`@Slf4j`**: `log.info()`, `log.error()` 등 로깅을 위한 Logger 자동 생성

```java
@Slf4j
@Service
public class OrderService {

    public void process(Long orderId) {
        log.info("주문 처리 시작 - orderId: {}", orderId);   // {}는 파라미터 플레이스홀더
        try {
            // ...
            log.debug("주문 처리 완료 - orderId: {}", orderId);
        } catch (Exception e) {
            log.error("주문 처리 실패 - orderId: {}", orderId, e);  // 마지막 파라미터로 예외 전달
        }
    }
}
```

**로그 레벨 (낮을수록 상세, 높을수록 중요)**

| 레벨 | 사용 상황 |
|---|---|
| `TRACE` | 가장 상세한 디버깅 (루프 내부 등) |
| `DEBUG` | 개발 중 상세 정보 |
| `INFO` | 정상 흐름 주요 이벤트 (운영 기본 레벨) |
| `WARN` | 잠재적 문제, 주의 필요 |
| `ERROR` | 오류 발생, 즉시 확인 필요 |

> **주의**: `log.error("실패: " + e.getMessage())` 처럼 문자열 연산으로 메시지를 만들면 레벨이 꺼져 있어도 연산이 실행된다. 반드시 `log.error("실패: {}", e.getMessage())` 형태의 플레이스홀더를 사용한다.

**`@FieldDefaults`**: 모든 필드에 일괄 접근제어자 적용

```java
@FieldDefaults(level = AccessLevel.PRIVATE)  // 모든 필드를 private으로
```

### ⚠️ `@Data` 사용 금지

`@Data` = `@Getter` + `@Setter` + `@ToString` + `@EqualsAndHashCode` + `@RequiredArgsConstructor`

실무에서 권장하지 않는 이유:
1. **원치 않는 `@Setter`** 생성 → 불변성 훼손
2. **`@ToString` 순환 참조** 위험
3. **의도 파악 어려움** → 필요한 어노테이션만 명시적으로 조합할 것

### Jackson 어노테이션과 조합

```java
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)   // null 필드 JSON에서 제외
public class ProductResponse {

    private Long id;
    private String name;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;   // 날짜를 지정 포맷 문자열로 변환
}
```

---

## 3. Builder 패턴: 복잡한 객체를 우아하게 생성하는 방법 🏗️

### 왜 Builder 패턴이 필요한가?

**문제 1: 점층적 생성자 패턴**
```java
// 어떤 순서로 넣어야 하는지 헷갈리고, 타입이 같은 파라미터 순서 실수가 잦다
Product product = new Product("Laptop", 1200.00, "A powerful laptop", 50, true);
```

**문제 2: Setter 방식**
```java
Product product = new Product();
product.setName("Laptop");
product.setPrice(1200.00);
// 객체가 완성되기 전까지 일관성이 깨진 상태 → 불변성 보장 불가
```

**Builder 패턴으로 해결**
```java
Product product = Product.builder()
    .name("Laptop")
    .price(new BigDecimal("1200.00"))
    .stock(50)
    .build();
```
- 필드 이름이 명시되어 **가독성 높음**
- 원하는 필드만 선택적 설정 가능
- `build()` 시점에 완전한 불변 객체 생성

### Lombok `@Builder`: 클래스 vs 생성자

**클래스에 `@Builder`**

모든 필드에 대한 빌더를 제공한다. 단순한 DTO, Response 객체에 적합.

```java
@Getter
@Builder
public class ProductResponse {
    private Long id;
    private String name;
    private BigDecimal price;

    @Builder.Default            // 필드 기본값을 빌더에 반영하려면 필수
    private boolean onSale = false;
}
```

> **주의**: 필드에 직접 초기값(`= false`)을 주면 `@Builder`는 이를 무시한다. `@Builder.Default`를 반드시 함께 사용해야 한다.

**생성자에 `@Builder`**

특정 파라미터만 빌더로 노출하여 **필수 값 강제** 및 **생성 시 유효성 검증**이 가능하다. 엔티티, 도메인 객체에 적합.

```java
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // JPA 요구사항
public class Product {
    private String name;
    private BigDecimal price;
    private String description;  // 빌더 외부에서 설정 불가

    @Builder
    public Product(String name, BigDecimal price) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("상품 이름은 필수입니다.");
        }
        this.name = name;
        this.price = price;
    }
}
```

**언제 무엇을 쓸까?**

| 상황 | 추천 방식 | 이유 |
|---|---|---|
| DTO, Response 객체 | 클래스에 `@Builder` | 모든 필드를 유연하게 설정 |
| Entity, 도메인 객체 | 생성자에 `@Builder` | 필수 값 강제 + 생성 규칙 보장 |
| 필드 기본값 필요 | 클래스 `@Builder` + `@Builder.Default` | 기본값과 유연함 동시 확보 |

---

## 4. Service 계층: 비즈니스 로직의 중심 🧠

Service 계층은 애플리케이션의 **두뇌** 역할을 한다.
- **Controller**: HTTP 요청/응답 처리 (얼굴)
- **Service**: 비즈니스 규칙 처리 (두뇌)
- **Repository**: DB 통신 (손)

### Service의 핵심 책임

1. **비즈니스 로직 처리**: "주문 시 재고 감소 → 쿠폰 적용 → 총액 계산 → 상태 변경" 등 일련의 흐름
2. **트랜잭션 관리**: 여러 DB 작업이 All-or-Nothing으로 처리되도록 보장
3. **계층 간 분리**: Controller가 DB 구조를, Repository가 비즈니스 규칙을 모르도록 중간 다리 역할

### 메서드 네이밍 규칙: `get` vs `find`

```java
// get: 반드시 존재함을 보장. 없으면 예외 발생
public User getUserById(Long id) {
    return userRepository.findById(id)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));
}

// find: 없을 수도 있음을 인정. Optional 반환
public Optional<User> findUserByEmail(String email) {
    return userRepository.findByEmail(email);
}
```

| 구분 | 계약 | 반환 타입 | 사용 시점 |
|---|---|---|---|
| `get` | 반드시 존재함을 보장 | `T` (없으면 예외) | 데이터가 반드시 있어야 다음 로직이 가능한 경우 |
| `find` | 없을 수도 있음을 인정 | `Optional<T>` | 존재 여부 자체가 비즈니스 분기점인 경우 |

### `@Transactional`

```java
@Transactional              // 쓰기 작업: All-or-Nothing 보장
public UserResponse save(UserRequest request) { ... }

@Transactional(readOnly = true)  // 읽기 작업: 성능 최적화 (flush 생략, DB 힌트)
public UserResponse getById(Long id) { ... }
```

> **Best Practice**: 읽기 전용 메서드에는 `readOnly = true`를 항상 붙여라. 불필요한 스냅샷 비교(Dirty Checking)를 생략하여 성능이 향상된다.

### 다른 도메인 데이터가 필요할 때

서비스 간 직접 주입보다 **Repository를 직접 주입**하는 것을 우선 고려한다.

```java
// 권장: 순환 참조 위험 없음
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;       // 다른 도메인 Repository 직접 주입
    private final ProductRepository productRepository;

    @Transactional
    public void create(Long userId, Long productId, int quantity) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));
        // ...
    }
}
```

> **⚠️ 순환 참조 주의**: `AService → BService → AService` 구조는 순환 참조 오류를 발생시킨다. Spring 생성자 주입 방식은 이를 **애플리케이션 시작 시점**에 감지해 준다.

#### ⚠️ Spring Bean 순환 참조 — BeanCurrentlyInCreationException

**순환 참조란?**

두 개 이상의 Bean이 서로를 의존하여 닭이 먼저냐 달걀이 먼저냐 상황이 발생하는 것이다.

```
AService → BService 주입 필요
BService → AService 주입 필요
→ Spring: "AService를 만들려면 BService가 필요한데, BService를 만들려면 AService가 필요함" → 불가능
```

```java
// ❌ 순환 참조 예시
@Service
@RequiredArgsConstructor
public class AService {
    private final BService bService;  // BService 필요
}

@Service
@RequiredArgsConstructor
public class BService {
    private final AService aService;  // AService 필요 → 순환!
}
```

**발생하는 문제**

| 주입 방식 | 발생 시점 | 오류 |
|---|---|---|
| **생성자 주입** (`@RequiredArgsConstructor`) | **애플리케이션 시작 시** 즉시 감지 | `BeanCurrentlyInCreationException` |
| **필드 주입** (`@Autowired`) | Spring Boot 2.6+ 이전은 시작은 되지만 | 런타임에서 예상치 못한 동작 |
| **세터 주입** (`@Autowired` on setter) | 시작은 되지만 | 불완전한 객체 주입 위험 |

> **생성자 주입이 권장되는 이유 중 하나**: 순환 참조를 **애플리케이션 시작 시점에 강제로 노출**시켜 런타임 버그로 숨어있지 않게 한다.
> Spring Boot 2.6부터는 **기본적으로 순환 참조를 금지**(`spring.main.allow-circular-references=false`)하므로, 필드 주입이라도 시작 시 감지된다.

**왜 위험한가?**

```
1. 애플리케이션이 아예 시작되지 않음 (생성자 주입 + Boot 2.6+)
2. 설령 시작되더라도, 초기화 순서 불명확 → NullPointerException 발생 가능
3. 코드 구조 자체가 단일 책임 원칙(SRP) 위반의 신호
```

**해결 방법 3가지**

```java
// ✅ 방법 1 (권장): 의존성 방향을 끊고 Repository를 직접 주입
@Service
@RequiredArgsConstructor
public class OrderService {
    private final UserRepository userRepository;   // UserService 대신 Repository 직접 사용
    private final ProductRepository productRepository;
}

// ✅ 방법 2: 공통 로직을 별도 서비스(또는 Component)로 추출
@Component  // 두 서비스가 모두 의존하는 공통 컴포넌트
@RequiredArgsConstructor
public class UserValidator {
    private final UserRepository userRepository;

    public User getOrThrow(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_USER));
    }
}

// ✅ 방법 3: ApplicationContext에서 지연 조회 (최후 수단, 권장 안 함)
@Service
public class AService {
    @Lazy  // 실제 사용 시점에 주입 (Bean 생성 시점 분리)
    @Autowired
    private BService bService;
}
```

> **핵심**: 순환 참조가 발생했다면 설계 문제의 신호다. 코드를 억지로 우회하기보다 **의존성 방향을 재설계**하는 것이 올바른 해결책이다.

---

## 5. MapStruct: 반복적인 객체 변환 코드를 지우는 강력한 도구 🗺️

Entity ↔ DTO 간 변환 코드는 필드가 많아질수록 반복적이고 오류가 발생하기 쉽다. MapStruct는 이를 **컴파일 시점에 자동 생성**한다.

```java
// 수동 변환: 반복적이고 필드 누락 실수 가능
public UserResponse toResponse(User user) {
    return UserResponse.builder()
        .id(user.getId())
        .email(user.getEmail())
        // .username(...) ← 이런 실수를 컴파일 시 잡을 수 없다
        .build();
}
```

### MapStruct의 장점

| 항목 | 설명 |
|---|---|
| 보일러플레이트 제거 | 인터페이스만 선언하면 구현체 자동 생성 |
| 컴파일 시점 타입 안전성 | 필드명/타입 불일치 → 컴파일 에러 |
| 높은 성능 | 리플렉션 미사용, 순수 Java 코드 생성 |

### 설정

```groovy
// build.gradle
implementation 'org.mapstruct:mapstruct:1.5.5.Final'
annotationProcessor 'org.mapstruct:mapstruct-processor:1.5.5.Final'
// Lombok과 함께 쓸 때는 mapstruct-processor가 lombok 뒤에 위치해야 함
annotationProcessor 'org.projectlombok:lombok'
annotationProcessor 'org.mapstruct:mapstruct-processor:1.5.5.Final'
```

### 기본 사용법

```java
@Mapper(componentModel = "spring")  // Spring Bean으로 등록
public interface UserMapper {

    UserResponse toUserResponse(User user);

    @Mapping(target = "password", source = "encodePassword")
    User toEntity(UserRequest request, String encodePassword);
}
```

```java
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserMapper userMapper;  // DI 주입 가능

    public UserResponse save(UserRequest request) {
        User user = userMapper.toEntity(request, encodedPassword);
        return userMapper.toUserResponse(userRepository.save(user));
    }
}
```

### `@Mapping`으로 복잡한 매핑 처리

**필드 이름이 다를 경우**

```java
@Mapping(target = "name", source = "productName")  // productName → name
ProductDto toDto(Product product);
```

**중첩 객체 평탄화 (Flattening)**

```java
// Order.user.username → OrderResponse.username 으로 직접 매핑
@Mapping(target = "orderId", source = "id")
@Mapping(target = "username", source = "user.username")  // 점(.)으로 경로 지정
OrderResponse toResponse(Order order);
```

**특정 필드 무시**

```java
@Mapping(target = "id", ignore = true)
@Mapping(target = "createdAt", ignore = true)
Product toEntity(ProductRequest request, Category category);
```

**`@MappingTarget`: 기존 객체에 덮어쓰기 (수정 시 활용)**

```java
// update 메서드: 기존 Entity 객체를 직접 수정
@Mapping(target = "id", ignore = true)
@Mapping(target = "createdAt", ignore = true)
void updateEntity(ProductRequest request, @MappingTarget Product product);
```

```java
// Service에서 활용
@Transactional
public ProductResponse update(Long id, ProductRequest request) {
    Product product = findProductById(id);
    productMapper.updateEntity(request, product);  // 기존 객체 필드 갱신
    return productMapper.toProductResponse(product);
}
```

### 컬렉션 매핑

MapStruct는 `List`, `Set` 등 컬렉션도 자동으로 매핑한다.

```java
@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toUserResponse(User user);

    // List<User> → List<UserResponse> 자동 처리
    List<UserResponse> toUserResponseList(List<User> users);
}
```

```java
// Service에서 사용
public List<UserResponse> getAll() {
    List<User> users = userRepository.findAll();
    return userMapper.toUserResponseList(users);  // 한 번에 변환
}
```

### `@AfterMapping` — 매핑 후 추가 처리

자동 매핑만으로 처리할 수 없는 복잡한 로직(조건부 필드, 계산된 값)을 매핑 후에 추가할 수 있다.

```java
@Mapper(componentModel = "spring")
public abstract class ProductMapper {  // 추상 클래스로 선언해야 @AfterMapping 사용 가능

    public abstract ProductResponse toProductResponse(Product product);

    @AfterMapping
    protected void setDiscountedPrice(Product product, @MappingTarget ProductResponse response) {
        // 자동 매핑 완료 후 실행 — 계산된 값을 추가
        if (product.isOnSale()) {
            response.setFinalPrice(product.getPrice().multiply(BigDecimal.valueOf(0.9)));
        } else {
            response.setFinalPrice(product.getPrice());
        }
    }
}
```

### MapStruct vs 수동 변환 선택 기준

| 상황 | 권장 방법 | 이유 |
|---|---|---|
| 단순 필드 대 필드 매핑 | MapStruct | 보일러플레이트 제거 |
| 복잡한 비즈니스 로직 포함 | 수동 변환 (정적 팩토리 메서드) | 명확한 로직 표현 |
| 대규모 프로젝트 | MapStruct + `@AfterMapping` 조합 | 생산성 + 유연성 |

---

## 6. CRUD 구현: 요청부터 데이터베이스 저장까지 💾

지금까지 배운 계층형 아키텍처 요소들이 협력하여 하나의 요청을 처리하는 전체 흐름이다.

```
Client (JSON) → [Controller] → [Service] → [Repository] → DB
                  검증          비즈니스 로직   DB 통신
```

### 사용자 등록 (`POST /api/users`) 전체 예시

**Controller**

```java
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)         // 성공 시 201 반환
    public ApiResponse<UserResponse> create(@Valid @RequestBody UserRequest request) {
        return ApiResponse.ok(userService.save(request));
    }
}
```

**Service**

```java
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse save(UserRequest request) {
        // 1. 이메일 중복 확인 (비즈니스 규칙)
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new DomainException(DomainExceptionCode.DUPLICATE_EMAIL);
        }
        // 2. 비밀번호 암호화 (보안 규칙)
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        // 3. DTO → Entity 변환 후 저장
        User savedUser = userRepository.save(userMapper.toEntity(request, encodedPassword));

        // 4. Entity → Response DTO 변환 후 반환
        return userMapper.toUserResponse(savedUser);
    }
}
```

**Repository**

```java
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);   // 이메일 중복 확인용
}
```

**SecurityConfig (BCrypt 빈 등록)**

```java
@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

#### BCryptPasswordEncoder란?

비밀번호를 안전하게 저장하기 위한 단방향 해시 암호화 구현체다.

**왜 BCrypt를 사용하는가?**

```
평문 저장    ❌ → DB 유출 시 비밀번호 바로 노출
MD5/SHA-1   ❌ → 레인보우 테이블 공격, 너무 빠른 연산 속도로 무차별 대입 가능
BCrypt      ✅ → Salt 자동 생성 + 느린 연산(의도적) + 단방향
```

**동작 원리**

```java
PasswordEncoder encoder = new BCryptPasswordEncoder();

// 암호화: 매번 다른 결과 (Salt가 다름)
String hash1 = encoder.encode("myPassword1234");
// "$2a$10$abc123..." 형태 (Salt + Hash 합쳐서 저장)

String hash2 = encoder.encode("myPassword1234");
// "$2a$10$xyz789..." ← hash1과 다름!

// 검증: 내부적으로 Salt를 추출해 비교 (단방향이지만 검증은 가능)
encoder.matches("myPassword1234", hash1);  // true
encoder.matches("wrongPassword", hash1);  // false
```

**핵심 특징**

| 특징 | 설명 |
|---|---|
| **단방향** | 암호화된 값으로 원본 복구 불가 |
| **Salt 자동 생성** | 같은 비밀번호도 매번 다른 해시 → 레인보우 테이블 방어 |
| **의도적 느린 연산** | `strength` 파라미터(기본 10)로 연산 비용 조절 → 무차별 대입 방어 |
| **검증 방법** | DB의 해시값과 `matches()`로 비교, 절대 복호화하지 않음 |

### RESTful API 설계 원칙

| HTTP 메서드 | URL | 상태 코드 | 용도 |
|---|---|---|---|
| `GET` | `/api/products` | 200 | 목록 조회 |
| `GET` | `/api/products/{id}` | 200 | 단건 조회 |
| `POST` | `/api/products` | **201** | 생성 |
| `PUT` | `/api/products/{id}` | 200 | 전체 수정 |
| `PATCH` | `/api/products/{id}` | 200 | 부분 수정 |
| `DELETE` | `/api/products/{id}` | **204** | 삭제 |

> **REST 핵심 원칙**: 자원(Resource)은 URL로, 행위(Verb)는 HTTP 메서드로 표현한다. URL에 동사(`/createProduct`, `/deleteUser`)를 사용하지 않는다.

#### PUT vs PATCH — 전체 수정 vs 부분 수정

**PUT — 리소스 전체 교체**

요청 바디로 전달된 데이터로 리소스 전체를 덮어쓴다. 보내지 않은 필드는 `null`이 되거나 기본값으로 초기화된다.

```
PUT /api/products/1
Body: { "name": "새 노트북" }
      ← price, stock 필드 생략

결과: { "id": 1, "name": "새 노트북", "price": null, "stock": null }
                                       ↑ 기존 데이터 사라짐!
```

**PATCH — 리소스 일부만 수정**

요청 바디로 전달된 필드만 변경하고, 나머지는 기존 값 유지.

```
PATCH /api/products/1
Body: { "name": "새 노트북" }

결과: { "id": 1, "name": "새 노트북", "price": 1200.00, "stock": 50 }
                                       ↑ 기존 값 유지
```

**Spring에서 PATCH 구현 패턴**

```java
// PATCH용 DTO — 모든 필드를 null 허용
@Getter
public class ProductPatchRequest {
    // @NotBlank 제거: null이면 수정 안 함을 의미
    private String name;
    private BigDecimal price;
    private Integer stock;
}

// Service에서 null 체크 후 선택적 업데이트
@Transactional
public ProductResponse patch(Long id, ProductPatchRequest request) {
    Product product = findProductById(id);

    if (request.getName() != null) {
        product.updateName(request.getName());
    }
    if (request.getPrice() != null) {
        product.updatePrice(request.getPrice());
    }
    // 변경 감지(Dirty Checking)로 자동 UPDATE
    return productMapper.toProductResponse(product);
}
```

> **실무 선택 기준**: 수정 화면에서 모든 필드를 항상 채워 보내는 폼(form) 방식이면 `PUT`, 특정 필드만 수정하는 인라인 편집이나 상태 변경이면 `PATCH`를 사용한다. 많은 실무 프로젝트에서는 단순화를 위해 `PUT`만 사용하기도 한다.

### 재고 관리 비즈니스 로직 예시

```java
// 구매 생성 시 재고 감소
@Transactional
public ProductResponse decreaseStock(Long id, Integer quantity) {
    Product product = findProductById(id);
    if (product.getStock() < quantity) {
        throw new DomainException(DomainExceptionCode.OUT_OF_STOCK);  // 400 Bad Request
    }
    product.decreaseStock(quantity);
    return productMapper.toProductResponse(product);
}
```

> **핵심**: 재고 감소처럼 **데이터 일관성이 중요한 로직**은 반드시 `@Transactional`로 감싸야 한다. 재고 확인과 감소 사이에 다른 트랜잭션이 끼어들어 음수 재고가 발생하는 것을 방지한다.

---

## 7. 계층형 아키텍처 전체 정리 🔁

오늘 배운 요소들이 실제로 어떻게 협력하는지 전체 그림을 정리한다.

```
[Client]
   ↓ JSON 요청
[Controller]
   - @Valid 로 요청 데이터 검증
   - @ResponseStatus 로 HTTP 상태 코드 지정
   ↓ DTO 전달
[Service]
   - @Transactional 로 트랜잭션 경계 설정
   - PasswordEncoder 로 비밀번호 암호화
   - 비즈니스 규칙 검증 (중복 이메일, 재고 확인 등)
   - MapStruct 로 DTO ↔ Entity 변환
   ↓ Entity 전달
[Repository]
   - JpaRepository 기본 CRUD
   - 필요 시 쿼리 메서드 / @Query 추가
   ↓
[Database]
```

### 오늘 사용한 주요 어노테이션 요약

| 어노테이션 | 위치 | 역할 |
|---|---|---|
| `@Valid` | Controller 파라미터 | 요청 DTO 검증 실행 |
| `@NotBlank`, `@Email` 등 | DTO 필드 | 검증 규칙 선언 |
| `@ResponseStatus` | Controller 메서드 | HTTP 응답 상태 코드 지정 |
| `@Transactional` | Service 메서드 | 트랜잭션 범위 설정 |
| `@Transactional(readOnly=true)` | Service 메서드 | 읽기 전용 최적화 |
| `@Getter`, `@Builder` 등 | 클래스 | Lombok 코드 자동 생성 |
| `@Mapper` | Mapper 인터페이스 | MapStruct 매핑 선언 |
| `@Mapping` | Mapper 메서드 | 커스텀 필드 매핑 규칙 |
| `@Bean` | Config 메서드 | Spring 빈 등록 |

---

## 8. Extract Method 패턴: 중복 로직을 private 메서드로 분리하기 🔧

**Extract Method**는 특정 디자인 패턴이라기보다, **리팩토링(Refactoring) 기법** 중 가장 기본이 되는 패턴이다. 여러 곳에서 반복되거나, 하나의 메서드가 너무 많은 일을 할 때 **일부 로직을 별도의 메서드로 추출**하여 코드를 정리한다.

### 왜 필요한가?

`ProductService`의 public 메서드들은 모두 "상품/카테고리 조회 + 예외 처리"라는 동일한 로직을 필요로 한다.

```java
// Extract Method 적용 전: 같은 코드가 여러 메서드에 중복
public ProductResponse getProductById(Long id) {
    Product product = productRepository.findById(id)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));
    // ...
}

public ProductResponse update(Long id, ProductRequest request) {
    Product product = productRepository.findById(id)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT)); // 중복
    // ...
}

public void deleteById(Long id) {
    Product product = productRepository.findById(id)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT)); // 중복
    // ...
}
```

### Extract Method 적용 후

반복되는 로직을 `private` 메서드로 추출한다.

```java
// 추출된 private 메서드
private Product findProductById(Long id) {
    return productRepository.findById(id)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));
}

private Category findCategoryIfPresent(Long categoryId) {
    if (categoryId == null) {
        return null;
    }
    return categoryRepository.findById(categoryId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CATEGORY));
}

// public 메서드는 비즈니스 흐름에만 집중
public ProductResponse update(Long id, ProductRequest request) {
    Product product = findProductById(id);               // 한 줄로 의도가 명확
    Category category = findCategoryIfPresent(request.getCategoryId());
    product.update(...);
    return productMapper.toProductResponse(product);
}
```

### 장점 정리

| 항목 | 설명 |
|---|---|
| **중복 제거 (DRY 원칙)** | 동일 로직이 한 곳에만 존재 |
| **단일 책임** | public 메서드는 비즈니스 흐름에만 집중 |
| **변경 용이성** | 예외 코드 변경 시 private 메서드 한 곳만 수정 |
| **가독성** | 메서드명이 의도를 설명 (`findProductById`) |

> **DRY 원칙 (Don't Repeat Yourself)**: 같은 코드를 두 번 이상 작성하지 마라. 중복 코드는 버그 수정 시 여러 곳을 동시에 수정해야 하는 위험을 만든다.

### `findCategoryIfPresent` — Null Object 패턴의 변형

`findCategoryIfPresent`는 메서드명에 `IfPresent`를 붙여, `categoryId`가 선택값(nullable)임을 호출하는 쪽에 명시적으로 알린다.

```java
private Category findCategoryIfPresent(Long categoryId) {
    if (categoryId == null) {
        return null;  // "카테고리 없음" 상태를 null로 표현
    }
    return categoryRepository.findById(categoryId)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_CATEGORY));
}
```

호출하는 쪽은 null 체크 없이 일관된 방식으로 사용할 수 있고, 메서드명만 봐도 "없을 수도 있다"는 의도가 전달된다.

### Extract Method 적용 기준

다음 중 하나라도 해당하면 Extract Method를 고려한다.

- **같은 코드가 2회 이상 반복**될 때
- 하나의 메서드가 **20줄을 초과**할 때
- 메서드 내부에 **주석이 필요한 블록**이 있을 때 (주석 대신 메서드명으로 의도 표현)
- 특정 로직의 **재사용 가능성**이 보일 때