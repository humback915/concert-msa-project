# 05. 로딩전략, N+1, 프록시, DTO분리

---

## 1. 데이터 로딩 전략

### 로딩 전략이 왜 필요한가?

JPA 로딩 전략이 필요한 이유는 **객체지향 프로그래밍(OOP)과 관계형 데이터베이스(RDB)가 데이터를 바라보는 방식이 근본적으로 다르기 때문**이다.

**객체의 세계 (OOP)**

- 객체는 메모리 위에서 서로를 직접 참조하며 연결된 **객체 그래프(Object Graph)** 형태를 띤다.
- 개발자는 `user.getOrders()` 처럼 점(.)하나로 연관 객체에 자유롭게 접근하기를 기대한다.

```
[User 객체] <----참조----> [Order 객체 목록]
```

**데이터베이스의 세계 (RDB)**

- 데이터는 객체 그래프가 아닌 각각의 **테이블**에 분리 저장된다.
- 연관된 데이터로 넘어가려면 반드시 `JOIN` 같은 별도의 SQL 연산이 필요하다.

```
[users 테이블]   [orders 테이블]   (서로 분리됨, JOIN으로만 연결)
```

**JPA의 딜레마와 해답**

> `userRepository.findById(1L)`로 User 하나를 요청했을 때,
> "연관된 Order 데이터도 지금 당장 함께 가져와야 할까, 나중에 필요할 때 가져올까?"

이 딜레마에 대한 해답이 **로딩 전략(Loading Strategy)** 이다.

- **즉시 로딩(Eager)**: JOIN을 사용해 한 번에 모든 데이터를 가져온다.
- **지연 로딩(Lazy)**: User만 먼저 가져오고, Order는 실제로 필요한 시점에 별도 쿼리로 가져온다.

로딩 전략은 객체 그래프 탐색의 **편의성**과 DB 조회의 **성능** 사이에서, **언제 어떻게 데이터를 가져올지 JPA에게 알려주는 지침**이다.

---

## 2. LAZY vs EAGER

### 지연 로딩 (Lazy Loading)

연관된 엔티티를 **실제로 사용하는 시점까지** 조회를 미루는 방식이다.
조회 시점에는 **프록시(Proxy)** 라는 가짜 객체를 대신 넣어두고, 실제 필드를 호출할 때 DB 쿼리가 실행된다.

```java

@OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
private List<Order> orders;

// 1. User만 조회 (orders 쿼리 없음)
User user = userRepository.findById(1L).get();

// 2. user.getOrders()는 아직 프록시(가짜 객체) 상태
System.out.

println("사용자 이름: "+user.getUsername());

// 3. 실제로 사용하는 시점에 orders 쿼리 실행
    System.out.

println("주문 개수: "+user.getOrders().

size());
```

```sql
-- 3번 시점에 실행되는 쿼리
SELECT *
FROM orders
WHERE user_id = ?
```

- **장점**: 초기 로딩이 빠르고, 당장 필요 없는 데이터를 조회하는 낭비를 막는다.
- **단점**: 데이터를 사용할 때마다 추가 쿼리가 발생할 수 있다. (N+1 문제로 이어짐)

### 즉시 로딩 (Eager Loading)

엔티티 조회 시 연관된 엔티티를 **항상 함께** 조회하는 방식이다.
JPA가 `JOIN` 쿼리를 사용하여 한 번에 모든 데이터를 가져온다.

```java

@OneToMany(mappedBy = "user", fetch = FetchType.EAGER)
private List<Order> orders;

// User 조회 시점에 orders까지 JOIN하여 한 번에 가져온다.
User user = userRepository.findById(1L).get();
```

```sql
-- 조회 즉시 실행되는 쿼리
SELECT u.*, o.*
FROM user u
         LEFT JOIN orders o ON u.id = o.user_id
WHERE u.id = ?
```

- **장점**: 연관 데이터를 즉시 사용 가능하며, 추가 쿼리가 없다.
- **단점**: 사용하지 않는 데이터도 항상 조회하여 메모리 낭비 및 성능 저하를 유발한다.

### LAZY vs EAGER 비교

| 항목           | LAZY (지연 로딩)     | EAGER (즉시 로딩)                |
|--------------|------------------|------------------------------|
| **조회 시점**    | 실제 사용 시          | 엔티티 조회 즉시                    |
| **방식**       | 프록시 객체 → 접근 시 쿼리 | JOIN 쿼리                      |
| **초기 로딩 속도** | 빠름               | 느림                           |
| **불필요한 조회**  | 없음               | 항상 발생 가능                     |
| **기본값**      | `@OneToMany`     | `@ManyToOne`, `@OneToOne` ⚠️ |

> ⚠️ **실무 원칙**: `@ManyToOne`, `@OneToOne`은 기본값이 EAGER이므로, **반드시 `fetch = FetchType.LAZY`를 명시**해야 한다.

---

## 3. N+1 문제 이해 및 해결

### N+1 문제란?

연관관계가 설정된 엔티티를 조회할 때, 첫 쿼리(1)의 결과로 N개의 데이터가 조회된 후,
이 N개 각각에 대해 연관 데이터를 얻기 위해 **N번의 추가 쿼리**가 발생하는 현상이다.

### N+1 발생 시나리오

**시나리오 1: LAZY + 반복문**

```java
List<User> users = userRepository.findAll(); // 쿼리 1번

for(
User user :users){
    // 각 user마다 orders 조회 쿼리 N번 발생
    System.out.

println(user.getOrders().

size());
    }
```

```
총 실행 쿼리: 1 + N번
```

**시나리오 2: EAGER + findAll()**

단건 조회(`findById`)는 JOIN으로 1번에 해결되지만, 목록 조회(`findAll`)는 다르다.

- `findAll()`에서 JOIN을 사용하면 → 한 User가 5개의 주문을 가질 경우 User 데이터가 5번 중복 → 데이터 부정확 + 페이징 불가
- 이를 피하기 위해 JPA는 루트 엔티티를 먼저 조회한 후, 각각의 연관 데이터를 N번 개별 조회한다.

```sql
-- 1번: 전체 User 조회
SELECT *
FROM user;

-- N번: 각 User의 orders 조회
SELECT *
FROM orders
WHERE user_id = 1;
SELECT *
FROM orders
WHERE user_id = 2;
...
```

### N+1 해결 방법

**해결책 1: Fetch Join - "처음부터 다 가져오기"**

JPQL의 `JOIN FETCH`를 사용하여 조회 시점에 연관 데이터를 함께 가져온다.

```java
// Repository
@Query("SELECT u FROM User u JOIN FETCH u.orders")
List<User> findAllWithOrders();
```

```sql
-- 실행되는 쿼리 (단 1번)
SELECT u.*, o.*
FROM user u
         JOIN orders o ON u.id = o.user_id
```

- **장점**: N+1을 원천 차단, 직관적이다.
- **주의**: 페이징 처리 불가, 2개 이상 컬렉션 동시 Fetch Join 불가.

**해결책 2: @BatchSize - "묶어서 가져오기"**

LAZY 로딩을 유지하면서, 연관 데이터 조회 시 지정한 `size`만큼 ID를 모아 `IN` 절 쿼리로 한 번에 조회한다.

```java

@BatchSize(size = 100)
@OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
private List<Order> orders = new ArrayList<>();
```

```sql
-- 1번: User 전체 조회
SELECT *
FROM user;

-- 묶음 조회 (100개씩 IN절)
SELECT *
FROM orders
WHERE user_id IN (1, 2, 3, .. ., 100);
```

- **장점**: LAZY 장점 유지, 쿼리 수를 `1 + (N / size)`로 대폭 감소.
- **주의**: IN절 파라미터가 너무 많으면 DB에 따라 성능 저하 가능.

### Fetch Join vs @BatchSize 비교

| 항목        | Fetch Join              | @BatchSize                |
|-----------|-------------------------|---------------------------|
| **적용 방법** | JPQL에 명시                | 어노테이션 설정                  |
| **쿼리 수**  | 1개                      | `1 + (N / size)` 개        |
| **페이징**   | 불가 ⚠️                   | 가능                        |
| **장점**    | N+1 원천 차단, 직관적          | LAZY 유지, 설정 간편            |
| **사용 시점** | 연관 데이터를 **항상** 함께 사용할 때 | 상황에 따라 필요할 수도, 아닐 수도 있을 때 |

### 최종 실무 전략

1. **모든 연관관계는 LAZY로 설정한다.**
    - `@ManyToOne`, `@OneToOne`에 반드시 `fetch = FetchType.LAZY` 명시
    - `@OneToMany`는 기본값이 LAZY이므로 그대로 사용

2. **연관 데이터가 필요한 곳에서는 Fetch Join으로 최적화한다.**

```java

@Query("SELECT u FROM User u JOIN FETCH u.orders WHERE u.id = :id")
Optional<User> findUserWithOrders(@Param("id") Long id);
```

---

## 4. Entity, DTO, Request, Response: 역할과 책임의 분리

### 왜 분리해야 하는가?

Entity를 API 요청/응답에 그대로 사용하면 다음 문제가 발생한다.

1. **보안 취약**: `password_hash` 같은 민감 정보가 외부에 노출된다.
2. **성능 저하**: API에 불필요한 모든 필드가 조회 및 전송된다.
3. **강결합**: DB 구조 변경이 API 응답 형식까지 영향을 미쳐 유지보수가 어려워진다.

### 각 객체의 역할

**Entity: DB 테이블과 1:1 매핑**

- JPA가 관리하는 영속성 계층의 핵심 객체
- 테이블 구조와 연관관계 표현에만 집중
- ⚠️ **절대 외부(Controller, API 응답)에 노출하지 않는다**

**DTO (Data Transfer Object): 계층 간 데이터 운반**

- 서비스, 컨트롤러 등 계층 간 데이터를 전달하는 순수한 운반용 객체
- 필요한 데이터만 선별하여 담는다, 별도 로직 없음

```java

@Getter
@Builder
@NoArgsConstructor
public class UserDto {

  private String username;

  @Setter
  private String email;
}
```

**Request: 클라이언트 입력 수신**

- 클라이언트 요청 데이터를 담는 객체
- `@NotNull`, `@Email` 등 **유효성 검증 로직**을 포함

```java

@Getter
public class UserRequest {

  @NotBlank(message = "사용자 이름은 필수입니다.")
  @Size(min = 2, max = 50)
  private String username;

  @NotBlank(message = "이메일은 필수입니다.")
  @Email(message = "유효한 이메일 형식이 아닙니다.")
  private String email;

  @NotBlank(message = "비밀번호는 필수입니다.")
  private String password;
}
```

**Response: 클라이언트 응답 반환**

- 민감 정보를 제외하고 화면에 필요한 데이터만 담아 반환

```java

@Getter
@Builder
public class UserResponse {

  private Long id;
  private String username;
  private String email;
}
```

### 객체 역할 비교

| 객체           | 역할          | 핵심 특징             |
|--------------|-------------|-------------------|
| **Entity**   | DB 테이블 표현   | JPA 관리, 외부 노출 금지  |
| **DTO**      | 계층 간 데이터 전달 | 필요 필드만 선별, 로직 없음  |
| **Request**  | 클라이언트 입력 수신 | 유효성 검증 포함         |
| **Response** | 클라이언트 응답 반환 | 민감 정보 제외, 필요 데이터만 |

### 데이터 흐름 (사용자 생성 API 예시)

```
Client
  │
  ▼  JSON 요청
[Request]  ← 유효성 검증 (@NotBlank, @Email 등)
  │
  ▼  Controller → Service
[DTO]      ← 서비스 로직에 필요한 데이터만 전달
  │
  ▼  Service → Repository
[Entity]   ← DB에 저장할 객체 생성
  │
  ▼  Repository → DB
  DB 저장
  │
  ▼  Service → Controller
[Response] ← 저장된 Entity에서 필요한 정보만 추출
  │
  ▼  JSON 응답
Client
```

각 객체를 역할에 맞게 분리하면 시스템이 더 **유연하고, 안전하며, 유지보수하기 쉬워진다.**

---

## 5. JPA Lazy Loading 라이프사이클

LAZY 로딩의 핵심 메커니즘인 **프록시(Proxy)** 가 어떻게 생성되고, 초기화되며, 예외를 던지는지 내부 동작 흐름을 이해한다.

### 1단계: 프록시 객체 생성

엔티티를 조회할 때 LAZY 필드는 실제 객체 대신 **프록시 객체**로 채워진다.

```java
@Entity
public class Order {
    @ManyToOne(fetch = FetchType.LAZY)
    private Member member;  // 실제 Member가 아닌 프록시가 주입됨
}

Order order = em.find(Order.class, 1L);
// 실행 SQL: SELECT * FROM orders WHERE id = 1
// member 필드 = Member$HibernateProxyXXXX (프록시)
```

### 2단계: 프록시 내부 구조

Hibernate는 런타임에 **CGLIB / ByteBuddy**로 실제 클래스의 서브클래스를 바이트코드 조작하여 프록시를 생성한다.

```
Member (실제 클래스)
    └── Member$HibernateProxy (바이트코드 생성 서브클래스)
            ├── target: Member = null     ← 실제 객체 (아직 null)
            ├── entityKey: EntityKey      ← PK 정보만 보관
            ├── session: SessionImpl      ← 영속성 컨텍스트 참조
            └── initialized: false        ← 초기화 여부
```

> **핵심**: 프록시는 PK 값과 세션 참조만 들고 있고, 실제 데이터는 없다.

### 3단계: get() 호출 전 상태

```java
Member proxy = order.getMember();  // 아직 DB 조회 안 함

proxy.getId();       // PK는 프록시가 직접 가지고 있으므로 DB 조회 없이 동작
proxy instanceof Member   // true  (서브클래스이므로)
proxy.getClass()          // Member$HibernateProxy (실제 클래스 아님!)
```

### 4단계: 초기화 트리거 (get() 호출 시점)

```java
proxy.getName();  // ← 여기서 초기화 발생!
```

내부 동작 순서:

```
1. 프록시의 intercept() 메서드 실행
2. initialized == false 확인
3. session.initializeProxy(proxy) 호출
4. SQL 실행: SELECT * FROM member WHERE id = ?
5. 결과를 target 필드에 실제 Member 객체로 세팅
6. initialized = true
7. target.getName() 위임하여 반환
```

### 5단계: 영속성 컨텍스트와의 관계

```
영속성 컨텍스트 (1차 캐시)
├── Order#1  → 실제 Order 객체
└── Member#5 → [프록시] (초기화 전)
                   ↓ getName() 호출 후
              → 실제 Member 객체 (프록시가 target을 감싸고 있음)
```

> **중요**: 초기화 후에도 프록시 객체 자체는 교체되지 않는다. 프록시 안의 `target`이 채워질 뿐이다.

### 6단계: LazyInitializationException 발생 조건

```java
Order order = em.find(Order.class, 1L);
em.close();  // 세션 종료 (영속성 컨텍스트 소멸)

order.getMember().getName();
// LazyInitializationException!
// 이유: 프록시가 초기화하려는데 세션이 없음
```

세션이 닫히면 프록시의 `session` 참조가 유효하지 않아 DB 조회가 불가하다.

Spring에서는 **트랜잭션 범위 밖**에서 LAZY 필드에 접근할 때 동일한 예외가 발생한다.

### 프록시 라이프사이클 전체 흐름

| 단계 | 상태 | 내용 |
|------|------|------|
| 엔티티 조회 | 프록시 생성 | PK + 세션만 보유, DB 미조회 |
| get() 호출 전 | 미초기화 | `target=null`, `initialized=false` |
| get() 호출 | 초기화 트리거 | SQL 실행, `target` 채움 |
| 초기화 후 | 완전한 데이터 | 이후 호출은 `target`에 위임 |
| 세션 종료 후 get() | 예외 | `LazyInitializationException` |

### 7단계: 프록시 유효 범위 - 복잡한 서비스 호출 시

프록시의 유효 범위는 **영속성 컨텍스트의 생명주기**와 같다. 기본적으로 트랜잭션 범위와 동일하다.

```
@Transactional 시작
    └─ 영속성 컨텍스트 OPEN
         ├─ Entity 조회 → 프록시 생성 → 1차 캐시에 보관
         ├─ 서비스 A 호출
         ├─ 서비스 B 호출  ← 같은 영속성 컨텍스트 공유 = 프록시 유효
         ├─ 서비스 C 호출
    └─ 영속성 컨텍스트 CLOSE
         └─ 프록시 무효화 (Detached 상태)
```

**트랜잭션 전파(Propagation)에 따른 차이**

`REQUIRED` (기본값) - 같은 영속성 컨텍스트 공유, 프록시 유효

```java
@Transactional  // 트랜잭션 A 시작
public void orderService() {
    Order order = orderRepo.findById(1L).get();
    Member proxy = order.getMember();  // 프록시 생성

    memberService.updateMember(proxy); // REQUIRED: 트랜잭션 A에 합류 → 프록시 유효
    paymentService.process(proxy);     // REQUIRED: 트랜잭션 A에 합류 → 프록시 유효
}
```

`REQUIRES_NEW` - 새 영속성 컨텍스트 생성, 프록시 단절

```java
@Transactional  // 트랜잭션 A
public void orderService() {
    Order order = orderRepo.findById(1L).get();
    Member proxy = order.getMember();  // 영속성 컨텍스트 A의 프록시

    logService.save(proxy);  // REQUIRES_NEW: 트랜잭션 B 새로 생성
                             // proxy는 영속성 컨텍스트 B에서 Detached 상태 ⚠️
}
```

```
영속성 컨텍스트 A (트랜잭션 A)           영속성 컨텍스트 B (트랜잭션 B)
├── orderService()                    └── logService.save()
└── proxy (Member#5)  ←── 단절 ───────── proxy는 여기선 이방인
```

**주의해야 할 시나리오**

```java
// 시나리오 1: 트랜잭션 없이 조회 후 사용
public void controllerLogic() {
    Order order = orderRepo.findById(1L).get(); // 세션 즉시 종료
    order.getMember().getName();  // LazyInitializationException ⚠️
}

// 시나리오 2: 트랜잭션 안에서 생성 후 밖에서 사용
@Transactional
public Order getOrder() {
    return orderRepo.findById(1L).get();
    // 반환 시 트랜잭션 종료 → Detached 상태로 반환
}
public void someMethod() {
    Order order = getOrder();      // Detached
    order.getMember().getName();   // LazyInitializationException ⚠️
}

// 시나리오 3: @Async 별도 스레드로 전달
@Transactional
public void orderService() {
    Order order = orderRepo.findById(1L).get();
    asyncService.doAsync(order.getMember()); // 별도 스레드 = 별도 영속성 컨텍스트
                                             // 프록시 초기화 불가 ⚠️
}
```

**프록시 유효 여부 정리**

| 상황 | 프록시 유효 여부 |
|------|---------------|
| 같은 `@Transactional` 범위 내 | 유효 |
| `REQUIRED` 전파로 합류한 서비스 | 유효 |
| `REQUIRES_NEW`로 새 트랜잭션 생성 | 무효 ⚠️ |
| 트랜잭션 종료 후 반환된 Entity | 무효 ⚠️ |
| `@Async` 별도 스레드로 전달 | 무효 ⚠️ |
| OSIV `true` 상태의 View 렌더링 | 유효 (비권장) |

**실무 원칙**

```
복잡한 서비스 로직일수록
→ 필요한 연관 데이터는 트랜잭션 안에서 미리 초기화
→ Fetch Join 또는 Hibernate.initialize()로 명시적으로 로딩
→ 트랜잭션 경계 밖으로 프록시를 넘기지 않는다
```

---

## 6. Spring 전체 구조에서 JPA Lazy 프록시의 위치

### Spring 애플리케이션의 두 종류 프록시

Spring 애플리케이션에는 목적이 다른 **두 종류의 프록시**가 존재한다.

```
┌──────────────────────────────────────────────────────────────┐
│                      Spring Application                       │
│                                                              │
│  ┌────────────────────────────────────────────────────────┐  │
│  │             Spring IoC Container (Bean 관리)            │  │
│  │                                                        │  │
│  │   [Controller]                                         │  │
│  │        ↓                                               │  │
│  │   [Service Bean]   ← ① Spring AOP 프록시               │  │
│  │   (@Transactional,   (@Service 빈을 감싸는 프록시)      │  │
│  │    @Async 등)                                          │  │
│  │        ↓                                               │  │
│  │   [Repository Bean] ← ① Spring AOP 프록시              │  │
│  │        ↓                                               │  │
│  │   [EntityManager]                                      │  │
│  │        ↓                                               │  │
│  │   ┌────────────────────────────────────────────────┐  │  │
│  │   │          Persistence Context (1차 캐시)         │  │  │
│  │   │                                                │  │  │
│  │   │   [실제 Entity 객체]                            │  │  │
│  │   │   [Lazy Proxy 객체] ← ② JPA Lazy 프록시        │  │  │
│  │   │                      (Entity를 감싸는 프록시)   │  │  │
│  │   └────────────────────────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────────┘  │
│                           ↓                                  │
│                       [Database]                             │
└──────────────────────────────────────────────────────────────┘
```

### 두 프록시 비교

| 구분 | ① Spring AOP 프록시 | ② JPA Lazy 프록시 |
|------|-------------------|-----------------|
| **위치** | Spring IoC 컨테이너 (Bean 계층) | Persistence Context (Entity 계층) |
| **무엇을 감싸나** | Spring Bean (`@Service`, `@Repository`) | Entity 객체 (`@Entity`) |
| **누가 만드나** | Spring 프레임워크 | Hibernate (JPA 구현체) |
| **목적** | 횡단 관심사 처리 (`@Transactional` 등) | 연관 엔티티의 지연 로딩 |
| **기술** | JDK Dynamic Proxy / CGLIB | CGLIB / ByteBuddy |

### 핵심: JPA Lazy 프록시는 Spring이 모르는 객체

```
Spring이 관리하는 것               Hibernate가 관리하는 것
────────────────────────           ──────────────────────────
@Service, @Repository              @Entity 객체들
→ Bean으로 IoC에 등록              → Persistence Context에 저장
→ Spring AOP 프록시 적용           → Lazy 프록시 생성
```

- Spring Bean이 **아니다**
- IoC 컨테이너 **밖**에 있다
- `EntityManager`가 관리하는 **Persistence Context 안**에만 존재한다
- 트랜잭션이 끝나 Persistence Context가 닫히면 프록시도 초기화할 수 없어 `LazyInitializationException`이 발생하는 이유가 바로 이것이다

### 실제 흐름

```java
// ① Spring AOP 프록시가 @Transactional로 트랜잭션을 열어줌
@Transactional
public void someService() {

    // ② EntityManager가 Persistence Context 생성
    // ③ Lazy 프록시가 Persistence Context 안에 생성됨
    Order order = orderRepository.findById(1L).get();
    // order.getMember() = Hibernate Lazy 프록시 (미초기화 상태)

    order.getMember().getName();
    // ④ Persistence Context가 살아있으므로 SQL 실행 후 정상 초기화

} // ⑤ 트랜잭션 종료 → Persistence Context 소멸 → 프록시 무효화
```

트랜잭션 범위 밖에서 LAZY 필드에 접근하면 `LazyInitializationException`이 발생하는 이유가 **⑤번 단계** 때문이다.

---

## 7. Hibernate 프록시 관련 설정

### 바이트코드 프록시 생성 방식 (`hibernate.bytecode.provider`)

Hibernate가 프록시를 만들 때 사용하는 라이브러리를 지정한다.

```yaml
spring:
  jpa:
    properties:
      hibernate:
        bytecode:
          provider: bytebuddy  # 기본값 (Hibernate 5.3+)
```

| 값 | 설명 |
|----|------|
| `bytebuddy` | Hibernate 5.3+ 기본값, 현재 표준 |
| `cglib` | 구버전 방식, 현재 비권장 |

### 엔티티별 프록시 비활성화 (`@Proxy`)

특정 엔티티에만 프록시 생성을 끄는 어노테이션이다.

```java
@Entity
@Proxy(lazy = false)  // 이 엔티티는 프록시 생성 안 함
public class Member {
    ...
}
```

> 해당 엔티티는 LAZY 설정이 있어도 항상 실제 객체로 즉시 조회된다.

### OSIV (Open Session In View)

Spring Boot의 핵심 프록시 관련 설정이다.

```yaml
spring:
  jpa:
    open-in-view: false  # 기본값은 true이나 false 권장
```

**`open-in-view: true` (기본값)**

```
HTTP 요청 시작
    └─ 세션(Persistence Context) OPEN
         ├─ Controller
         │    └─ Service (@Transactional)
         │         └─ Repository → DB 조회 (Lazy 프록시 생성)
         │    ← 트랜잭션 종료 (세션은 아직 살아있음!)
         ├─ View 렌더링
         │    └─ Lazy 프록시 접근 가능 (세션이 열려있으므로)
    └─ 세션 CLOSE
```

**`open-in-view: false` (권장)**

```
HTTP 요청 시작
    ├─ Controller
    │    └─ Service (@Transactional)
    │         ├─ 세션 OPEN
    │         ├─ Repository → DB 조회
    │         └─ 세션 CLOSE (트랜잭션 종료와 함께)
    ├─ View 렌더링
    │    └─ Lazy 프록시 접근 → LazyInitializationException ⚠️
```

| 설정 | 장점 | 단점 |
|------|------|------|
| `true` | View에서 Lazy 접근 가능, 편리 | DB 커넥션을 요청 내내 점유, 성능 저하 |
| `false` | 커넥션 조기 반납, 성능 좋음 | Service 안에서 필요한 데이터를 미리 가져와야 함 |

### 세션 없이 Lazy 로딩 허용 (`enable_lazy_load_no_trans`)

```yaml
spring:
  jpa:
    properties:
      hibernate:
        enable_lazy_load_no_trans: true  # 안티패턴, 사용 비권장
```

세션이 없어도 Lazy 초기화를 허용하지만, 접근할 때마다 새 세션을 열고 닫는 방식이라 성능이 매우 나빠진다. 사용하지 않는 것이 원칙이다.

### 실무 권장 설정 정리

```
1. open-in-view: false          (커넥션 낭비 방지)
2. 모든 연관관계 FetchType.LAZY  (불필요한 조회 방지)
3. 필요한 곳에만 Fetch Join 적용 (N+1 해결)
4. enable_lazy_load_no_trans    (건드리지 않음)
```

---

## 8. 프록시 직접 접근

Hibernate가 제공하는 유틸리티 메서드로 프록시에 직접 접근할 수 있다.

### `Hibernate.initialize()` - 강제 초기화

세션이 살아있는 상태에서 원하는 시점에 직접 프록시를 초기화한다.

```java
@Transactional
public void example() {
    Order order = orderRepository.findById(1L).get();

    // 프록시 상태 (미초기화)
    Member memberProxy = order.getMember();

    // 직접 강제 초기화 (SQL 실행됨)
    Hibernate.initialize(memberProxy);

} // 트랜잭션 종료 후에도 memberProxy는 이미 초기화된 상태
```

### `Hibernate.isInitialized()` - 초기화 여부 확인

```java
Member proxy = order.getMember();

if (!Hibernate.isInitialized(proxy)) {
    // 아직 초기화 안 됨
    Hibernate.initialize(proxy);
}

System.out.println(proxy.getName()); // 안전하게 접근
```

### `Hibernate.unproxy()` - 실제 객체 꺼내기

```java
Member proxy = order.getMember();

// 프록시를 벗겨서 실제 Member 객체를 반환
Member realMember = Hibernate.unproxy(proxy, Member.class);

System.out.println(proxy.getClass());      // Member$HibernateProxy
System.out.println(realMember.getClass()); // Member (실제 클래스)
```

> `instanceof` 비교나 `getClass()` 체크가 필요할 때 사용한다.

### `PersistenceUnitUtil` - 특정 필드 로딩 여부 확인

```java
@Autowired
EntityManagerFactory emf;

public void check(Order order) {
    PersistenceUnitUtil util = emf.getPersistenceUnitUtil();

    boolean loaded = util.isLoaded(order, "member");
    System.out.println(loaded); // true / false
}
```

### 직접 접근 메서드 정리

| 메서드 | 용도 |
|--------|------|
| `Hibernate.initialize(proxy)` | 프록시 강제 초기화 (SQL 실행) |
| `Hibernate.isInitialized(proxy)` | 초기화 여부 확인 |
| `Hibernate.unproxy(proxy)` | 프록시 제거, 실제 객체 반환 |
| `PersistenceUnitUtil.isLoaded()` | 특정 필드 로딩 여부 확인 |

> **주의**: 위 메서드들은 모두 세션(트랜잭션)이 살아있는 상태에서만 유효하다.
> `Hibernate.initialize()`도 세션이 없으면 동일하게 `LazyInitializationException`이 발생한다.

---

## 9. JPA 저장(Save) 시 주의사항

N+1 문제는 **조회(SELECT)** 에서만 발생한다. 저장(INSERT/UPDATE) 자체에는 N+1이 없지만, 별개의 주의사항이 존재한다.

### CascadeType 설정

```java
@OneToMany(mappedBy = "parent", cascade = CascadeType.PERSIST)
private List<Child> children;
```

- `cascade = PERSIST` 없으면 자식 엔티티를 **따로 save** 해야 한다.
- 설정 없이 자식을 함께 저장하면 `TransientPropertyValueException` 발생한다.

### 연관관계 주인(Owner) 설정

JPA에서 외래키(FK)는 **연관관계 주인** 쪽에서만 관리된다. `mappedBy`가 붙은 쪽은 읽기 전용이다.

```java
// 잘못된 예: mappedBy 쪽(주인이 아님)만 설정 → DB에 FK 반영 안 됨
parent.getChildren().add(child);

// 올바른 예: FK가 있는 쪽(주인)에 설정 → DB에 반영됨
child.setParent(parent);
```

### 양방향 연관관계 편의 메서드

양쪽을 모두 설정하지 않으면 트랜잭션 내 **1차 캐시와 DB 불일치**가 발생할 수 있다.

```java
// Parent 엔티티 안에 편의 메서드 작성
public void addChild(Child child) {
    this.children.add(child);  // 1차 캐시(객체 그래프) 동기화
    child.setParent(this);     // 연관관계 주인(FK) 설정
}
```

### 대량 저장 시 배치 처리

```java
// 나쁜 예: 100건 개별 save → INSERT 100번
for (Child child : children) {
    childRepository.save(child);
}

// 좋은 예: saveAll로 배치 처리
childRepository.saveAll(children);
```

`application.yml`에 배치 크기를 설정하면 INSERT를 묶어서 전송할 수 있다.

```yaml
spring:
  jpa:
    properties:
      hibernate:
        jdbc:
          batch_size: 50
```

> **주의**: `@GeneratedValue(strategy = IDENTITY)` 전략(MySQL 기본)은 Hibernate가 INSERT 후 PK를 즉시 확인해야 하므로 **배치 INSERT가 비활성화**된다. 배치 저장이 중요하다면 `SEQUENCE` 전략을 고려한다.

### 저장 관련 주의사항 요약

| 항목 | 문제 | 해결 |
|------|------|------|
| Cascade 미설정 | 자식 엔티티 저장 누락 | `CascadeType.PERSIST` 추가 |
| 연관관계 주인 미설정 | FK가 DB에 반영 안 됨 | 주인 쪽(`child.setParent()`)에 설정 |
| 양방향 한쪽만 설정 | 1차 캐시 불일치 | 편의 메서드로 양쪽 동기화 |
| 개별 save 반복 | INSERT 과다 발생 | `saveAll()` + `batch_size` 설정 |
