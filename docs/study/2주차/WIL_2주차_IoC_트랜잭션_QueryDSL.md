# [WIL] 2주차 - Spring이 나 대신 객체를 만들어준다고? IoC부터 QueryDSL까지

---

## 들어가며

솔직히 말하면 이번 주 초반에는 "그냥 `new` 쓰면 되는 거 아닌가?"라는 생각을 계속 했다. 근데 한 주를 지나고 나서 보니, 내가 당연하게 생각했던 코드 방식들이 얼마나 많은 문제를 안고 있었는지 하나씩 보이기 시작했다. IoC/DI부터 시작해서 트랜잭션, 영속성 컨텍스트, QueryDSL까지 — 이번 주는 "왜 이렇게 해야 하는가"에 대한 답을 찾는 한 주였다.

---

## 이번 주 배운 것

### 🛠 무엇을 배웠나요?

#### 1. IoC / DI — "왜 내가 직접 `new`로 만들면 안 되는가?"

처음에는 Spring이 객체를 대신 만들어준다는 게 그냥 편의 기능처럼 느껴졌다. 근데 이게 단순한 편의가 아니라 **설계 원칙**의 문제였다.

`new`로 직접 객체를 만들면, 그 클래스는 특정 구현체에 **강하게 묶여버린다(Tight Coupling)**. 예를 들어 `UserController` 안에서 `new UserServiceImpl()`을 직접 쓰면, 나중에 `NewUserServiceImpl`로 바꾸고 싶을 때 Controller 코드를 직접 건드려야 한다. 하나 바꾸면 다른 데도 바꿔야 하는 도미노가 생긴다.

Spring의 IoC 컨테이너는 이 문제를 해결한다. 객체 생성의 **제어권을 컨테이너에게 넘겨서(Inversion of Control)**, 클래스는 "나는 `UserService` 타입이 필요해"라고 선언만 하면 된다. 어떤 구체적인 구현체가 들어올지는 컨테이너가 결정한다. 덕분에 클래스 간의 결합이 느슨해지고(Loose Coupling), 코드 변경의 파급 효과가 최소화된다.

**왜 생성자 주입인가?**

DI 방식이 세 가지(생성자, 수정자, 필드)가 있다는 걸 배웠는데, 실무에서 생성자 주입을 강력하게 권장하는 이유가 명확해졌다:

- `final` 키워드로 의존성을 **불변**으로 만들 수 있다 → 생성 이후 누군가가 몰래 바꿔치기할 수 없다
- 순환 참조가 있을 때 **애플리케이션 시작 시점**에 바로 터진다 → 필드 주입은 런타임까지 숨어있다가 터진다
- 테스트 코드에서 Spring 없이 순수 Java로도 쉽게 의존성을 주입할 수 있다

`@RequiredArgsConstructor` 하나면 `final` 필드에 대한 생성자가 자동 생성된다. 코드도 짧고, 안전하고, 테스트도 쉽다. 고민할 이유가 없다.

---

#### 2. 계층형 아키텍처 — "왜 Controller, Service, Repository로 나눠야 하는가?"

처음 배울 때 "그냥 Controller에 다 쓰면 안 되나?"라는 생각을 했다. 작은 프로젝트에서는 실제로 다 써도 돌아가긴 한다. 그런데 이 구조가 있어야 하는 이유를 알게 됐다.

```
Client → [Controller: 문지기] → [Service: 두뇌] → [Repository: 손]
```

- Controller가 DB 구조를 알면 안 된다. DB 테이블이 바뀌면 Controller도 바꿔야 한다.
- Repository가 비즈니스 규칙을 알면 안 된다. "재고 부족이면 주문 불가"는 비즈니스 규칙이고, Repository는 그냥 데이터 꺼내오는 역할이다.
- 각 계층이 **자기 책임만** 가지면, 변경이 생겼을 때 그 계층만 수정하면 된다.

"분리"가 귀찮음이 아니라 **변경 비용을 줄이는 투자**라는 걸 이번 주에 체감했다.

---

#### 3. 공통 응답과 전역 예외 처리 — "왜 에러를 한 곳에서 처리해야 하는가?"

초반에 각 Controller마다 `try-catch`를 써서 에러를 처리하는 방식을 생각했는데, 이 방식의 문제점이 금방 보였다:

- 에러 응답 형식이 API마다 들쭉날쭉해진다
- 예외 처리 코드가 비즈니스 로직과 뒤섞여 코드 가독성이 떨어진다
- 새로운 예외 타입이 생기면 모든 Controller를 다 수정해야 한다

`@RestControllerAdvice` + `@ExceptionHandler` 조합으로 **전역 예외 처리기**를 하나 만들면, 모든 Controller는 예외를 그냥 던지기만 하면 된다. 처리는 한 곳에서 한다. 그리고 `ApiResponse<T>` 공통 응답 객체로 감싸면, 성공이든 실패든 항상 같은 모양의 JSON이 나온다.

클라이언트 입장에서 생각하면 당연한 요구다 — "어떤 API는 에러가 이렇게 생겼고, 저 API는 저렇게 생겼어요"는 말이 안 된다.

---

#### 4. Bean Validation — "왜 컨트롤러에서 검증하는가?"

`@NotBlank`, `@Email`, `@Min` 같은 어노테이션으로 입력값을 검증하는 건 배우기 쉬웠다. 근데 "왜 Service가 아닌 Controller에서?"라는 생각이 들었다.

답은 단순했다: **불량 데이터는 가능한 한 빨리, 입구에서 차단해야 한다.** 이메일 형식이 잘못된 요청이 Service까지, DB까지 내려가서 처리된다는 건 낭비다. 문지기(Controller)가 입구에서 걸러야 한다.

그리고 `@Valid` vs `@Validated`의 차이도 명확해졌다. 검증 그룹(Groups)이 필요할 때는 `@Validated`를 써야 한다. 생성 시에는 비밀번호가 필수인데 수정 시에는 선택인 상황 같은 걸 표현하려면 그룹이 필요하다.

---

#### 5. Lombok & Builder & MapStruct — "왜 보일러플레이트를 없애야 하는가?"

단순히 "코드가 짧아진다"의 문제가 아니었다.

**`@Builder`**: 생성자에 파라미터가 5개 넘어가면 어떤 순서로 넣어야 하는지 헷갈린다. 같은 타입의 파라미터(String name, String email)는 순서를 바꿔도 컴파일 에러가 안 난다. Builder는 필드 이름을 명시하니까 이런 실수를 원천 차단한다.

**`@ToString` 순환 참조**: `@Data`나 `@ToString`을 Entity에 그냥 붙이면 양방향 연관관계에서 `StackOverflowError`가 난다. `Order.toString()` → `user.toString()` → `orders.toString()` → 무한반복. 로그 한 줄 찍다가 서버가 죽을 수 있다는 게 충격적이었다.

**MapStruct**: Entity → DTO 변환을 수동으로 하면 필드를 빠뜨리거나 타입을 잘못 매핑해도 컴파일 에러가 안 난다. MapStruct는 컴파일 시점에 잡아준다. 인터페이스 선언 하나로 구현체가 자동 생성되는 것도 인상적이었다.

---

#### 6. 트랜잭션과 영속성 컨텍스트 — "왜 save() 없이 업데이트가 될까?"

`@Transactional`이 없으면 왜 문제인지를 계좌 이체 예시로 이해했다. A 계좌 잔액 감소 성공, B 계좌 잔액 증가 도중 서버 장애 → 돈이 사라진다. 트랜잭션으로 묶으면 "둘 다 성공하거나 둘 다 실패(롤백)"가 보장된다.

근데 가장 인상 깊었던 건 **Dirty Checking**이었다. JPA는 영속성 컨텍스트에 엔티티를 올려둘 때 원본 스냅샷을 같이 저장한다. 트랜잭션이 끝나기 직전(Flush 시점)에 현재 상태와 스냅샷을 비교해서 다르면 자동으로 UPDATE 쿼리를 날린다.

```java
@Transactional
public void updateName(Long id, String newName) {
    User user = userRepository.findById(id).get(); // 영속 상태
    user.changeName(newName); // 스냅샷과 달라짐
    // save() 호출 없음! 커밋 시 자동으로 UPDATE 실행됨
}
```

"어? 이게 왜 저장돼?" → 스냅샷 비교가 자동으로 일어나기 때문이다. 이 개념을 이해하고 나니 JPA가 왜 `save()`를 생략해도 되는 경우가 있는지 비로소 납득됐다.

---

#### 6-1. `readOnly = true`와 Read/Write DB 분리 — "왜 조회 메서드에 readOnly를 붙여야 하는가?"

`@Transactional(readOnly = true)`가 단순히 "읽기 전용입니다"라는 주석 역할만 하는 게 아니라는 걸 이번에 제대로 이해했다. 동작 레벨이 두 가지다.

**JPA 레벨 효과 (항상 동작)**

`readOnly = true`이면 JPA가 Dirty Checking과 스냅샷 저장을 아예 건너뛴다. 조회만 하는 메서드에서 굳이 변경 감지를 할 필요가 없으니 메모리와 CPU를 아낄 수 있다. 이건 Read DB가 없어도 무조건 이득이다.

**DB 라우팅 레벨 효과 (설정이 있어야 동작)**

`readOnly = true`는 내부적으로 `Connection.setReadOnly(true)`를 호출한다. 여기서 핵심 질문이 생겼다 — "조회 메서드는 Read DB(Replica)로, 쓰기 메서드는 Write DB(Primary)로 보내고 싶은데, 어떻게 구분하지?"

서비스 레이어에서 패턴은 간단하다:

```java
@Service
@Transactional(readOnly = true)  // 클래스 기본값: 모든 메서드 → Read DB
public class ProductService {

    // Read DB로 (기본값 상속)
    public ProductResponse getById(Long id) { ... }
    public List<ProductResponse> getAll() { ... }

    @Transactional  // readOnly = false로 오버라이드 → Write DB
    public ProductResponse create(ProductRequest request) { ... }

    @Transactional  // Write DB
    public void delete(Long id) { ... }
}
```

조회가 많은 서비스에서 클래스 레벨 `readOnly = true`를 기본으로 깔고, 쓰기 메서드에만 `@Transactional`을 오버라이드하면 Write DB 부담을 자연스럽게 줄일 수 있다.

그런데 이게 실제로 Read DB로 라우팅되려면 인프라 설정이 필요하다. 그냥 `readOnly = true`만 붙인다고 DB가 알아서 Read Replica로 보내주지 않는다.

**왜 `LazyConnectionDataSourceProxy`가 필수인가**

이게 핵심인데, Spring은 트랜잭션이 시작될 때 DB 커넥션을 **먼저** 가져온 뒤에 `readOnly` 설정을 적용한다. 즉, 설정 없이는 이미 Write DB에 커넥션이 맺어진 상태에서 `readOnly = true`가 적용되는 것이다. 라우팅의 의미가 없어진다.

```
[LazyConnectionDataSourceProxy 없을 때]
트랜잭션 시작 → Write DB 커넥션 획득 → readOnly 설정 → 이미 늦음!

[LazyConnectionDataSourceProxy 있을 때]
트랜잭션 시작 → readOnly 여부 먼저 판단 → 맞는 DB에 커넥션 획득 → 올바르게 분리됨 ✅
```

`LazyConnectionDataSourceProxy`는 실제 DB 커넥션 획득을 최대한 늦춰서, `readOnly` 판단이 끝난 뒤에 Read/Write 중 맞는 DB로 연결되도록 한다. `AbstractRoutingDataSource`는 이 시점에 `isCurrentTransactionReadOnly()`를 확인해 어느 DataSource를 고를지 결정한다.

결론적으로 Write DB에 부담을 줄이는 완전한 구성은 이렇다:

```
서비스 메서드의 readOnly 여부
    ↓
LazyConnectionDataSourceProxy (커넥션 획득 지연)
    ↓
AbstractRoutingDataSource (read? write? 분기)
    ↓
Read Replica / Write Primary 중 선택해서 커넥션
```

이 구성을 갖추면, 단순히 서비스 레이어에서 `@Transactional(readOnly = true)`와 `@Transactional`을 올바르게 붙이는 것만으로 인프라 레벨의 DB 분리가 자동으로 따라온다.

---

#### 7. QueryDSL — "왜 쿼리를 문자열로 쓰면 위험한가?"

JPQL은 결국 문자열이다. `"SELECT u FROM User u WHERE u.usrname = :name"` — `username`을 `usrname`으로 오타를 내도 컴파일러는 아무 말도 안 한다. 이 쿼리가 실제로 실행되는 순간에야 RuntimeException으로 터진다.

QueryDSL은 컴파일 시점에 Q클래스를 생성해서 이 문제를 없앤다. `QUser.user.usrname`처럼 오타를 내면 Java 컴파일러가 즉시 "그런 필드 없다"고 알려준다.

동적 쿼리에서 더 강력함이 드러난다. 조건이 있을 수도 없을 수도 있는 검색 기능을 JPQL로 만들면 `if`문으로 문자열을 조합하는 지저분한 코드가 된다. `BooleanExpression`을 메서드로 분리하면:

```java
.where(nameContains(name), priceGoe(minPrice), priceLoe(maxPrice))
```

null인 조건은 알아서 무시된다. 가독성도 높고, 각 조건 메서드는 다른 쿼리에서 재사용할 수 있다.

---

### 🤯 어디서 막혔나요?

**순환 참조가 생각보다 훨씬 위험했다**

`@ToString` 순환 참조는 이론으로 읽을 때는 "그냥 exclude 하면 되겠네"라고 생각했는데, 실제로 이게 StackOverflowError로 이어지고 `Error`이기 때문에 `@ControllerAdvice`에서도 잡기 힘들다는 걸 알게 됐다. 로그 한 줄 찍다가 서버가 멈출 수 있다는 게 실감이 안 됐다가, 직접 재현해보고 나서야 "진짜 위험하다"가 됐다.

Spring DI 순환 참조(`AService → BService → AService`)는 처음에 `@Lazy`로 억지로 해결하려는 생각이 들었는데, 사실 이건 설계 문제의 신호라는 점이 인상 깊었다. 억지로 우회하기보다 의존성 방향을 다시 생각해야 한다는 것. Repository를 직접 주입하거나, 공통 로직을 별도 Component로 추출하는 게 올바른 해결책이라는 걸 이해하는 데 시간이 좀 걸렸다.

**Dirty Checking이 처음에 마법처럼 느껴졌다**

`save()`를 호출하지 않았는데 DB에 업데이트가 된다는 게 처음에 납득이 안 됐다. 영속성 컨텍스트와 스냅샷 개념을 정확히 이해하고 나서야 "아, 이게 그냥 자동으로 비교하는 거구나"가 됐다. 마법이 아니라 명확한 메커니즘이 있었다.

**QueryDSL 빌드 설정**

Q클래스가 생성이 안 돼서 당황했는데, Gradle `compileJava` 태스크를 직접 실행해야 한다는 걸 몰랐다. `build.gradle` 설정이 맞아도 IDE에서 소스로 인식 안 되는 경우가 있어서 `annotationProcessor` 경로 설정을 다시 확인해야 했다.

---

### 💡 어떻게 해결했나요?

- **순환 참조**: `@ToString(of = {"id", "name"})` 처럼 원시 타입 필드만 명시하는 방식으로 해결. 아예 `@ToString`을 Entity에 붙이지 않는 것이 가장 안전하다는 결론.
- **Dirty Checking 이해**: 영속성 컨텍스트 → 스냅샷 → Flush 순서를 다시 정리하면서 납득함. `@Transactional` 범위 밖에서는 준영속 상태가 되어 Dirty Checking이 동작하지 않는다는 것도 함께 이해.
- **QueryDSL 빌드**: `clean` 후 `compileJava`를 명시적으로 실행하고, `build/generated/querydsl` 경로를 IDE의 소스 디렉토리로 등록.

---

## 느낀 점 & 다음 주 목표

이번 주의 핵심은 "왜?"를 이해하는 것이었다. 각 기술이 존재하는 이유가 항상 **이전 방식의 문제점**에서 나왔다. `new`의 강한 결합 → IoC/DI, 문자열 JPQL의 타입 불안전 → QueryDSL, 중복된 예외 처리 코드 → `@RestControllerAdvice`. 이렇게 보니까 기술 자체를 외우는 것보다 "어떤 문제를 해결하려고 만들었는가"를 기억하는 게 훨씬 오래 간다는 걸 느꼈다.

그리고 Dirty Checking처럼, 내가 직접 짠 코드가 예상과 다르게 동작하는 걸 만났을 때 "이게 왜 되지?"를 그냥 넘기지 않고 파고드는 습관이 생긴 것 같다. 그 과정에서 배운 게 가장 오래 남는다.

**다음 주 목표**

- Spring Security를 배울 것 같은데, JWT와 인증/인가 흐름을 단순히 코드로만 치는 게 아니라 "왜 세션 방식 대신 토큰 방식을 쓰는가"를 먼저 이해하고 들어가고 싶다.
- QueryDSL 페이징과 성능 최적화(`PageableExecutionUtils`, N+1 해결)를 실제 프로젝트에 적용해보고 싶다.
- 이번 주에 Dirty Checking과 `@Transactional` 범위를 실수로 잘못 설정해서 업데이트가 안 되는 상황을 만들었는데, JPA 동작을 더 확실히 잡기 위해 영속성 컨텍스트 관련 부분을 한 번 더 코드로 검증해볼 계획이다.

---

## 이번 주 핵심 한 줄 요약

| 개념 | 왜 필요한가 |
|---|---|
| IoC / DI | `new`로 직접 만들면 변경이 전파된다. 컨테이너에 위임하면 구현체를 바꿔도 사용 클래스는 건드리지 않아도 된다 |
| 생성자 주입 | 불변성 보장, 테스트 용이성, 순환 참조 조기 발견 세 가지를 동시에 얻는다 |
| 계층형 아키텍처 | 각 계층이 자기 책임만 가져야 변경의 파급 효과가 최소화된다 |
| 전역 예외 처리 | 에러 응답 형식을 한 곳에서 통제하면 클라이언트가 예측 가능해진다 |
| Bean Validation | 불량 데이터는 입구(Controller)에서 차단해야 낭비가 없다 |
| Builder 패턴 | 파라미터가 많은 생성자는 순서 실수를 유발한다. 빌더는 필드명을 명시해서 이를 막는다 |
| @Transactional | "전부 성공, 아니면 전부 롤백"이 보장돼야 데이터 일관성이 유지된다 |
| Dirty Checking | JPA가 스냅샷과 비교해 자동으로 UPDATE를 날린다. save()가 없어도 트랜잭션 내에서 변경은 반영된다 |
| readOnly = true + DB 분리 | 클래스 레벨 readOnly 기본값 + 쓰기 메서드 오버라이드. LazyConnectionDataSourceProxy 없이는 readOnly 힌트가 있어도 Write DB에 붙는다 |
| QueryDSL | JPQL 문자열 오타는 런타임에서야 터진다. Q클래스로 컴파일 시점에 잡는다 |