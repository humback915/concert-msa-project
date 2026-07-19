# [WIL] 1주차 - "왜 Spring이 이렇게 생겼는지" 드디어 이해했다

---

## 들어가며

Spring Boot 프로젝트를 시작하면서 처음에는 그냥 "설정이 많네" 정도로만 느꼈다. 근데 한 주를 지나고 나서 보니, Spring의 구조 하나하나가 다 이전 시대의 문제를 해결하기 위해 만들어진 것이었다. EJB가 왜 욕을 먹었는지, IoC가 왜 필요한지, JPA가 왜 탄생했는지 — 역사적 맥락을 따라가다 보니 "왜 이렇게 해야 하는가"의 답이 보이기 시작했다.

---

## 이번 주 배운 것

### 🛠 무엇을 배웠나요?

#### 1. Spring이 EJB를 이긴 이유 — "내 비즈니스 로직이 왜 프레임워크에 종속되어야 하는가?"

Spring이 처음 나왔을 때 Java 엔터프라이즈 세계의 표준은 EJB(Enterprise JavaBeans)였다. EJB로 비즈니스 로직을 작성하려면 반드시 `javax.ejb.SessionBean` 같은 컨테이너 종속 클래스를 상속해야 했다.

```java
// EJB 시대의 서비스 코드
public class OrderService extends javax.ejb.SessionBean {
    // 비즈니스 로직이 EJB 컨테이너에 완전히 종속
    // EJB 없이는 테스트도 불가능
}
```

이 구조의 문제는 명확하다:
- EJB 컨테이너 없이는 단위 테스트가 불가능하다
- 프레임워크를 바꾸면 비즈니스 로직 전체를 다시 써야 한다

Rod Johnson은 2003년에 "비즈니스 로직은 순수한 Java 객체(POJO)로 작성할 수 있어야 한다"고 주장하며 Spring을 만들었다. 덕분에 지금 우리가 쓰는 `@Service` 어노테이션은 프레임워크에 종속된 상속이 아니라 단순한 메타데이터일 뿐이다. 클래스 자체는 여전히 순수한 Java 객체다.

---

#### 2. IoC와 DI — "왜 `new`로 직접 만들면 안 되는가?"

Spring의 핵심 원리인 IoC(제어의 역전)와 DI(의존성 주입)는 같은 문제를 해결한다.

직접 `new`로 객체를 만들면 **강한 결합(Tight Coupling)**이 생긴다:

```java
// 강한 결합 — UserServiceImpl을 NewUserServiceImpl로 바꾸려면
// UserController 코드를 직접 수정해야 한다
public class UserController {
    private final UserService userService = new UserServiceImpl(); // 여기를 손봐야 함
}
```

IoC 컨테이너는 이 제어권을 Spring이 가져간다. 클래스는 "나는 `UserService` 타입이 필요해"라고 선언만 하면 된다. 어떤 구현체가 들어올지는 컨테이너가 결정한다.

결과적으로 구현체를 바꿔도 Controller 코드는 한 줄도 변경하지 않아도 된다. 이게 **느슨한 결합(Loose Coupling)**이다.

Bean Scope 개념도 여기서 중요하다. 기본 Scope가 `singleton`인 이유도 명확하다 — 요청마다 `new`로 객체를 만들고 GC가 수거하는 과정이 반복되면 메모리 낭비와 성능 저하가 심각해지기 때문이다. Spring은 서버 부팅 시 Bean을 미리 만들어두고 재사용한다. 이것이 인스턴스 풀링의 핵심이다.

---

#### 3. AOP — "왜 트랜잭션 코드가 비즈니스 로직 안에 있어야 하는가?"

AOP(관점 지향 프로그래밍)가 없던 시대를 상상해보자:

```java
// AOP 없이 — 모든 서비스 메서드에 트랜잭션 코드가 중복
public void placeOrder(Order order) {
    log.info("주문 시작");
    transaction.begin();
    try {
        // 비즈니스 로직 (5줄)
        transaction.commit();
    } catch (Exception e) {
        transaction.rollback();
    }
    log.info("주문 완료");
}
```

비즈니스 로직보다 인프라 코드가 더 많다. AOP를 쓰면 `@Transactional` 하나로 이 모든 반복을 없앤다. Spring은 런타임에 프록시 객체를 만들어 메서드 호출을 가로채 트랜잭션을 관리한다.

여기서 **Self-Invocation** 문제가 이해됐다. `@Transactional`은 프록시를 통해서만 동작하는데, 같은 클래스 내부에서 자기 자신의 메서드를 `this.method()`로 직접 호출하면 프록시를 거치지 않는다. 그래서 트랜잭션이 적용되지 않는 것이다.

---

#### 4. Docker + Flyway — "왜 DB 환경도 코드로 관리해야 하는가?"

DB를 직접 설치하면 팀원마다 환경이 달라진다. Docker로 PostgreSQL을 컨테이너로 실행하면 `docker run` 한 줄로 누구나 동일한 DB 환경을 갖는다.

Flyway는 여기서 더 나아가 DB 스키마 변경 이력 자체를 코드로 관리한다. 팀 개발에서 내가 로컬에서 테이블 컬럼을 추가했는데 팀원이 모른다면? Flyway SQL 파일을 `git push`하면 팀원이 앱을 실행하는 순간 자동으로 스키마가 동기화된다.

한 가지 중요한 규칙 — **한 번 실행된 파일은 절대 수정하면 안 된다.** Flyway는 체크섬으로 파일을 추적하기 때문에 기존 파일을 수정하면 오류가 난다. 변경이 필요하면 새 버전 파일을 추가해야 한다. 버전은 항상 증가해야 하고 되돌릴 수 없다. 이건 Git과 같은 철학이다.

---

#### 5. ORM과 JPA — "왜 SQL 대신 객체로 데이터를 다루는가?"

과거에는 JDBC로 SQL을 직접 작성했다. 데이터 하나를 꺼내려면 SQL 작성, `ResultSet`으로 결과 수신, Java 객체로 한 필드씩 변환하는 과정이 필요했다. 비즈니스 로직보다 데이터 변환 코드가 더 많았다.

이 문제의 근본 원인은 **객체-관계 불일치(Object-Relational Impedance Mismatch)**다. Java는 객체 지향, DB는 관계형 테이블 구조 — 두 세계를 이어주는 다리가 ORM이다.

그런데 Hibernate를 직접 쓰면 모든 코드가 Hibernate에 종속된다. 그래서 JPA라는 표준 명세가 등장했다. JPA는 인터페이스고, Hibernate는 그 구현체다. Spring Data JPA는 Hibernate 위에서 Repository 인터페이스만으로 CRUD를 완성해준다.

```
JDBC → MyBatis → Hibernate → JPA 표준화 → Spring Data JPA
(직접 SQL)        (ORM)      (표준 인터페이스)  (추상화 극대화)
```

`JpaRepository`를 상속하면 `save()`, `findById()`, `findAll()` 등이 구현 없이 바로 동작한다. Spring이 시작 시 `SimpleJpaRepository`를 기반으로 프록시 구현체를 자동 생성해주기 때문이다.

---

#### 6. HikariCP — "왜 매번 새로운 DB 연결을 만들면 안 되는가?"

DB 연결(Connection)을 맺는 과정에는 TCP/IP 핸드셰이크, DB 인증 등 꽤 무거운 작업이 포함된다. 요청마다 이 과정을 반복하면 응답 속도가 심각하게 느려진다.

HikariCP는 커넥션을 미리 여러 개 만들어 풀(Pool)에 저장해두고, 요청이 오면 빌려주고 다 쓰면 반납받는다. 'Hikari(히카리)'가 일본어로 '빛'이라는 의미인데, 이름처럼 극단적인 성능 최적화를 추구한다. Spring Boot 2.0부터 기본 커넥션 풀로 채택된 이유가 있다.

---

#### 7. 연관관계 설계 — "왜 `@ManyToMany`는 실무에서 쓰면 안 되는가?"

주문(Order)과 상품(Product)은 서로 N:N 관계다. JPA의 `@ManyToMany`를 쓰면 중간 테이블이 자동 생성되는데, 이게 왜 문제인가:

1. 주문 수량(`quantity`), 주문 시점 가격(`price`) 같은 **추가 컬럼을 저장할 수 없다**
2. 중간 테이블 조작을 JPA가 마음대로 해서 예측 불가한 쿼리가 발생한다

그래서 실무에서는 중간 테이블을 **별도 엔티티로 승격**한다. `OrderProduct` 엔티티를 만들고, `Order → OrderProduct ← Product`로 1:N + N:1 두 관계로 풀어내는 것이다.

여기서 중요한 설계 포인트 — 연결 테이블에 왜 `price`를 별도로 저장하는가? 상품 가격은 언제든 변경될 수 있다. 만약 `product.price`를 그대로 참조하면, 내가 어제 10만원에 주문한 상품의 가격이 오늘 9만원으로 바뀌면 주문 내역도 바뀌어 버린다. 주문 내역에는 **결제가 이루어진 그 시점의 가격**이 기록되어야 한다. 이것이 데이터의 **역사성(History) 보존**이다.

---

#### 8. LAZY vs EAGER 로딩 — "왜 기본값이 LAZY인가?"

JPA가 `User`를 조회할 때 연관된 `Order` 목록도 함께 가져올지 나중에 가져올지를 결정해야 한다. 이게 로딩 전략이다.

**EAGER(즉시 로딩)** 을 기본으로 쓰면 어떤 일이 생기는가:

```
Users 100명 조회 (1번 쿼리)
→ 각 User의 Orders 개별 조회 (100번 쿼리)
→ 합계 101번 쿼리 실행 (N+1 문제)
```

이것이 **N+1 문제**다. 목록 조회에서 JOIN을 쓰면 User 1명이 5개의 주문을 가질 때 같은 User 데이터가 5번 중복되어 데이터가 부정확해지고 페이징도 불가능해진다. 그래서 JPA는 루트 엔티티를 먼저 조회하고 연관 데이터를 N번 개별 조회하는데, 이게 N+1의 근본 원인이다.

**LAZY(지연 로딩)** 는 사용 시점까지 조회를 미룬다. 필요 없는 데이터를 처음부터 안 가져오니 기본적으로 더 효율적이다. 그래서 `@OneToMany`의 기본값이 LAZY인 것이다.

단, `@ManyToOne`과 `@OneToOne`의 기본값은 EAGER라는 게 함정이다. 실무에서는 **모든 연관관계에 `fetch = FetchType.LAZY`를 명시**하고, 필요한 곳에서만 Fetch Join으로 한 번에 가져오는 방식을 사용한다.

```java
// Fetch Join — 필요한 연관 데이터를 단 1번의 쿼리로
@Query("SELECT u FROM User u JOIN FETCH u.orders")
List<User> findAllWithOrders();
```

---

### 🤯 어디서 막혔나요?

**JDK 버전 혼돈**

첫 날부터 막혔다. Homebrew로 JDK 21을 설치했는데 `java -version`에서 JDK 25가 출력됐다. 이유는 PATH 순서 문제였다. `/opt/homebrew/opt/openjdk@21/bin`이 PATH에 없어서 시스템에 이미 설치된 JDK 25가 우선 적용된 것이다.

IntelliJ Gradle JVM 설정에서도 막혔다. `/opt/homebrew/opt/openjdk@21`을 경로로 넣었더니 "JRE, not a JDK" 오류가 났다. Homebrew 설치 JDK는 macOS 번들 구조를 따라서 한 단계 더 들어가야 했다:
```
/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
```
이걸 못 찾아서 한참 헤맸다.

**`@Builder`를 클래스 레벨에 붙이면 안 된다는 것**

처음에 `@Builder`를 Entity 클래스 레벨에 붙였더니 `id`, `createdAt` 같이 자동 관리되어야 하는 필드까지 빌더로 설정할 수 있게 되었다. 생성자 레벨에 붙여야 한다는 걸 이해하는 데 시간이 걸렸다. 생성자에 붙이면 그 생성자에 포함된 필드만 빌더로 노출된다.

**LAZY와 EAGER, 언제 무엇을 써야 하는지**

처음에는 "EAGER가 편하지 않나? 한 번에 다 가져오니까"라고 생각했다. N+1 문제를 직접 쿼리 로그로 확인하고 나서야 "아, 이게 실제로는 얼마나 많은 쿼리를 날리는 건지"가 체감됐다. 이론으로만 읽을 때와 로그로 직접 볼 때의 충격이 달랐다.

---

### 💡 어떻게 해결했나요?

**JDK 문제**: `~/.zshrc`에 `JAVA_HOME`과 `PATH`를 명시적으로 설정해서 해결했다. 그리고 IntelliJ 경로는 `Contents/Home`까지 지정하면 된다는 걸 알았다.

**`@Builder`**: 생성자 레벨에만 붙이는 패턴을 확립했다. 클래스 레벨 `@Builder`는 `id`, `createdAt` 같은 자동 관리 필드까지 열어버리므로 Entity에서는 절대 사용하지 않는다.

**N+1 문제**: 기본은 전부 LAZY로 설정하고, 연관 데이터가 반드시 필요한 조회에서만 `JOIN FETCH`를 사용하는 원칙을 세웠다. `@BatchSize`는 컬렉션 조회에서 Fetch Join의 대안으로 사용할 수 있다는 것도 배웠다.

---

## 느낀 점 & 다음 주 목표

이번 주의 핵심은 "왜 이렇게 설계되었는가"를 이해하는 것이었다. Spring이 EJB를 대체한 이유, JPA가 JDBC를 대체한 이유, Flyway가 필요한 이유 — 모든 기술이 이전 시대의 고통에서 나왔다는 게 보이기 시작했다.

특히 Entity 설계에서 **역사성 보존** 개념이 인상 깊었다. 주문 시점의 가격을 연결 테이블에 별도로 저장하는 것 — 이건 단순한 코딩 규칙이 아니라 실제 비즈니스 데이터를 어떻게 다뤄야 하는지에 대한 사고방식이었다.

**다음 주 목표**

- IoC/DI 기반 위에서 실제 CRUD API를 설계하고 구현하는 것을 배운다고 하는데, 이번 주에 이해한 "계층 분리의 이유"를 기반으로 Controller → Service → Repository 흐름이 어떻게 맞물리는지 직접 손으로 익혀보고 싶다.
- N+1 문제를 Fetch Join으로 해결하는 것을 실제 코드로 검증해보고, 어떤 상황에서 `@BatchSize`가 더 적합한지 비교해보고 싶다.
- JDK PATH 문제같은 환경 셋업 이슈로 시간을 낭비하지 않도록 개발 환경 설정을 문서화해두려 한다.

---

## 이번 주 핵심 한 줄 요약

| 개념 | 왜 필요한가 |
|---|---|
| POJO / Spring | EJB는 비즈니스 로직을 컨테이너에 종속시켰다. Spring은 순수 Java 객체로 비즈니스 로직을 작성할 수 있게 해방시켰다 |
| IoC / DI | `new`로 직접 만들면 구현체에 강하게 묶인다. 컨테이너가 주입하면 구현체가 바뀌어도 사용 클래스를 건드리지 않아도 된다 |
| AOP | 트랜잭션, 로깅 같은 공통 관심사를 비즈니스 로직에서 분리하지 않으면 모든 메서드에 중복 코드가 쌓인다 |
| Docker | 개발자마다 환경이 다르면 "내 로컬에서는 되는데" 문제가 생긴다. Docker로 환경 자체를 코드로 관리한다 |
| Flyway | 코드는 Git으로 관리하는데 DB 스키마는? Flyway가 DB 변경 이력을 버전 파일로 관리해서 팀 전체 동기화를 보장한다 |
| HikariCP | DB 연결은 비싸다. 미리 만들어두고 재사용하면 응답 속도가 극적으로 빨라진다 |
| ORM / JPA | JDBC는 SQL과 객체 변환 코드가 비즈니스 로직보다 많다. ORM은 객체 중심으로 DB를 다루게 해준다 |
| 대리 키 | 이메일 같은 자연 키는 언제든 변경될 수 있다. 비즈니스와 무관한 대리 키(BIGINT)가 안전하다 |
| @ManyToMany 금지 | 중간 테이블에 추가 컬럼을 넣을 수 없다. 연결 엔티티로 승격해서 직접 제어해야 한다 |
| 역사성 보존 | 현재 데이터를 참조하면 과거 기록이 바뀐다. 주문 시점의 가격은 그 순간 값을 복사해서 저장해야 한다 |
| LAZY Loading | EAGER는 N+1 문제를 유발한다. 기본은 LAZY, 필요한 곳에서만 Fetch Join으로 가져온다 |