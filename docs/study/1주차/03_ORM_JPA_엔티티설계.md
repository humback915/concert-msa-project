# 03. ORM, JPA, 엔티티설계

---

## 1. ORM과 Spring Data JPA, Hibernate 이해 🧐

Spring Data JPA는 Java Persistence API(JPA)를 기반으로 데이터를 다루는 데 필요한 코드를 최소화하여 생산성을 높이는 프레임워크입니다.
Hibernate는 JPA의 구현체로, 자바 객체와 데이터베이스 간의 매핑(ORM)을 수행합니다.

### 데이터베이스 연동 기술의 흐름

```
JDBC (직접 SQL) → MyBatis (SQL Mapper) → JPA/ORM (객체 중심)
```

- **JDBC / SQL Mapper** 시절에는 서비스 로직이 SQL에 의존했고, DB가 집계·필터링 등 많은 역할을 담당했습니다.
- **ORM** 으로 넘어오면서 필터·정렬 등을 서버(애플리케이션) 레이어로 이동시킬 수 있게 되었습니다.
    - DB는 증설이 어렵고, 서버는 증설이 쉽기 때문에 → **서버에 부하를 분산**하는 방향으로 설계합니다.
    - 이로 인해 "큰 쿼리 1번보다 작은 쿼리 여러 번"이 현대 아키텍처에서 더 선호되는 경향이 있습니다.

> **Q. 작은 쿼리 여러 번이면 커넥션을 잡아먹지 않나요?**
> A. 맞습니다. 이 문제를 해결하기 위해 **커넥션 풀(Connection Pool)** 을 사용합니다. 커넥션을 미리 만들어두고 재사용하기 때문에, 매번 새 커넥션을 만드는
> 오버헤드 없이 빠르게 쿼리를 실행할 수 있습니다.

---

### ORM의 등장 배경: 객체-관계 불일치 문제

- **과거 방식 (JDBC)**
    - 자바 코드 내에 SQL을 직접 작성하고, `ResultSet` 결과를 다시 자바 객체로 한 줄씩 변환해야 했습니다.

      ```java
      // 옛날 방식 (JDBC)
      String sql = "SELECT * FROM users WHERE id = ?";
      PreparedStatement pstmt = connection.prepareStatement(sql);
      pstmt.setLong(1, 1L);
  
      ResultSet rs = pstmt.executeQuery();
      User user = new User();
      if (rs.next()) {
          user.setId(rs.getLong("id"));
          user.setUsername(rs.getString("username"));
      }
      ```

- **객체-관계 불일치 (Object-Relational Impedance Mismatch)**
    - 자바는 **객체 지향** 언어, 데이터베이스는 **관계형(테이블)** 구조 → 두 패러다임의 차이로 인해 핵심 비즈니스 로직보다 데이터 변환·SQL 작성에 더 많은
      시간을 소모했습니다.

---

### ORM과 Hibernate

- **ORM(Object-Relational Mapping)**
    - 객체-관계 불일치 문제를 해결하는 기술입니다. 객체와 DB 테이블을 자동으로 매핑하여, SQL 없이 객체 중심으로 데이터를 다룰 수 있게 해줍니다.

- **Hibernate**
    - ORM 개념을 구현한 가장 대표적인 프레임워크입니다.
    - `userRepository.save(user);`처럼 객체 중심으로 코드를 작성하면, Hibernate가 적절한 SQL을 생성·실행합니다.

- **ORM의 장점**
    - **생산성 향상**: 비즈니스 로직에 집중 가능
    - **유지보수 용이**: 객체 모델만 수정하면 됨
    - **DB 독립성**: 특정 DB에 종속되지 않는 코드 작성 가능
    - **고급 기능**: 지연 로딩(Lazy Loading), 캐싱 등 성능 최적화

---

### JPA와 Spring Data JPA

- **벤더 종속성(Vendor Lock-in) 문제**
    - Hibernate만 사용하면 모든 코드가 Hibernate에 종속 → 다른 ORM으로 전환 시 전체 수정 필요

- **JPA(Java Persistence API)**
    - ORM 기술에 대한 **표준 명세(Specification)** 이자 규칙입니다.
    - `@Entity`, `@Id` 같은 어노테이션과 `persist()`, `find()` 같은 메서드를 표준으로 정의합니다.
    - **주의**: JPA 자체는 실제 동작하는 코드가 아니라, ORM 구현체들이 따라야 할 '설계도(인터페이스)'입니다.

- **관계 요약**

  | 계층 | 역할 |
                  |---|---|
  | **JPA** | 표준 명세 (인터페이스·설계도) |
  | **Hibernate** | JPA를 실제로 구현한 대표적인 구현체 |
  | **Spring Data JPA** | Hibernate 등 JPA 구현체를 더 쉽게 사용하도록 감싼 스프링 모듈. `Repository` 인터페이스만으로 개발 가능 |

---

## 2. Flyway를 활용한 DB 형상 관리 🗄️

애플리케이션 코드는 Git으로 버전 관리하는데, **데이터베이스 스키마는 어떻게 관리할까요?** Flyway는 DB의 변경 이력을 코드로 관리하는 **DB 마이그레이션 자동화 도구
**입니다.

### 왜 필요한가?

팀 단위 개발 시 각자 로컬 DB에서 작업하다 보면 스키마가 달라집니다. 이 변경 내역이 공유되지 않으면 → **DB 동기화 지옥** 발생. Flyway는 모든 DB 변경 사항을
파일로 기록하여 팀 전체가 동일한 스키마 버전을 유지하도록 합니다.

### 동작 원리

Flyway의 핵심은 **`flyway_schema_history`** 메타데이터 테이블입니다.

1. 앱 시작 시 `flyway_schema_history` 테이블 존재 여부 확인 → 없으면 자동 생성
2. 마이그레이션 파일 위치(`locations`) 스캔
3. 기록과 파일 목록 비교 → 미실행 파일 탐색
4. 새 SQL 파일들을 **버전 순서대로** 실행(migrate)
5. 실행 성공 시 버전·이름·실행 시간 등을 `flyway_schema_history`에 기록

### 설정 및 사용법

- **`build.gradle` 의존성 추가**

  ```groovy
  dependencies {
      implementation 'org.flywaydb:flyway-core'
      implementation 'org.flywaydb:flyway-mysql'
  }
  ```

- **`application.yml` 설정**

  ```yaml
  spring:
    flyway:
      enabled: true
      locations: classpath:db/migration
      baseline-on-migrate: true # 기존 테이블이 있는 DB에 Flyway를 처음 적용할 때
  ```

- **마이그레이션 파일 명명 규칙**: `V<버전>__<설명>.sql` (V, 언더스코어 2개 `__` 필수)

  ```
  V2__create_users_table.sql
  ```

  ```sql
  CREATE TABLE users
  (
      id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
      name       VARCHAR(50)  NOT NULL,
      email      VARCHAR(255) NOT NULL UNIQUE,
      password   VARCHAR(255) NOT NULL,
      created_at TIMESTAMP             DEFAULT CURRENT_TIMESTAMP,
      updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
  );
  ```

### 장점

- **신뢰성 있는 DB 배포**: 개발/스테이징/운영 환경 모두 동일한 스키마 보장
- **명확한 변경 이력**: 누가, 언제, 어떤 이유로 DB를 변경했는지 추적 가능
- **손쉬운 동기화**: `git pull` 후 앱 실행만으로 최신 스키마 자동 적용

---

## 3. HikariCP를 이용한 DB 커넥션 풀 관리 🏊

### 커넥션 풀이란?

DB 접속(Connection) 객체를 미리 여러 개 만들어 **풀(Pool)** 에 저장해두고, 필요할 때마다 빌려 쓰고 반납하는 기술입니다.

매번 새로운 연결을 만드는 비싼 과정(TCP/IP 핸드셰이크, DB 인증 등)을 생략하여 **애플리케이션 응답 속도와 성능을 크게 향상**시킵니다.

### 서버 요청부터 커넥션 연결과 DB 통신 과정

```
클라이언트 요청
     ↓
Spring 애플리케이션 (서비스 레이어)
     ↓
HikariCP 커넥션 풀에서 커넥션 대여 (이미 연결된 커넥션 재사용)
     ↓
JPA / Hibernate → SQL 생성
     ↓
DB 서버로 쿼리 전송 & 결과 수신
     ↓
커넥션을 풀에 반납
     ↓
클라이언트에 응답
```

### 왜 Spring Boot는 HikariCP를 선택했는가?

과거에는 **Apache Commons DBCP**, **Tomcat-JDBC Pool** 등이 널리 사용되었습니다. **HikariCP**는 바이트 코드 레벨까지 최적화하는
극단적인 성능 개선으로 기존 커넥션 풀들을 압도했고, 벤치마크에서 월등한 성능과 안정성을 입증하여 **Spring Boot 2.0부터 기본 커넥션 풀로 채택**되었습니다.

> 'Hikari(히카리)'는 일본어로 **'빛'** 을 의미하며, 이름처럼 빛의 속도를 지향합니다.

### 장단점

**장점**

- **압도적인 성능**: 바이트 코드 조작, Lock 최소화 등 저수준 최적화
- **높은 안정성**: 커넥션 누수(Leak) 방지, 유휴 커넥션 효과적 관리
- **간결한 구성**: 필요한 핵심 옵션만으로 쉽게 설정 가능
- **활발한 유지보수**: Spring Boot 기본 채택으로 거대한 사용자층 확보

**단점**

- **제한적인 고급 기능**: 일부 특수 모니터링·확장 기능이 부족할 수 있음
- **복잡한 내부 구조**: 내부 동작을 깊게 디버깅해야 할 때 진입 장벽 높음

### `application.yml` 설정

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 10       # 최대 커넥션 개수
      connection-timeout: 30000   # 커넥션 대기 최대 시간 (ms)
      max-lifetime: 1800000       # 커넥션 최대 수명 (ms)
```

---

## 4. JPA Entity 설계 📝

JPA 엔티티(Entity)는 DB 테이블에 대응하는 자바 클래스입니다. `@Entity` 어노테이션이 붙은 클래스는 JPA가 관리하는 '영속 객체'가 됩니다.

아래 `User.java`를 기준으로 핵심 어노테이션을 설명합니다.

```java

@Entity
@Getter
@DynamicInsert
@DynamicUpdate
@Table(name = "users")
@FieldDefaults(level = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  @Column(nullable = false, length = 50)
  String name;

  @Column(nullable = false, unique = true)
  String email;

  @Column(nullable = false)
  String password;

  @Column(name = "created_at", nullable = false, updatable = false)
  @CreationTimestamp
  LocalDateTime createdAt;

  @Column(name = "updated_at")
  @UpdateTimestamp
  LocalDateTime updatedAt;

  @Builder
  public User(String name, String email, String password) {
    this.name = name;
    this.email = email;
    this.password = password;
  }
}
```

---

### `@Entity`와 `@Table`

- **`@Entity`**: 이 클래스가 JPA가 관리하는 엔티티임을 선언합니다. **필수 어노테이션**입니다.
    - 기본 생성자(no-args constructor)가 반드시 필요하며, `final` 클래스에는 사용 불가
- **`@Table(name = "users")`**: 매핑될 DB 테이블 이름 지정. 생략 시 클래스명을 그대로 사용합니다.

---

### 네이밍 컨벤션

- **camelCase → snake_case 자동 변환**
    - Spring Boot의 기본 네이밍 전략(`SpringPhysicalNamingStrategy`)이 자동 변환합니다.
    - `createdAt` 필드 → DB 컬럼 `created_at` 자동 매핑
    - `@Column(name = "created_at")`처럼 명시적으로 써주면 더 명확합니다.

- **DB 예약어 주의**
    - `USER`, `ORDER`, `GROUP` 등은 DB 예약어일 수 있어 테이블·컬럼명으로 사용 시 SQL 오류 위험
    - 위 코드에서 `User` 엔티티의 테이블명을 `user`가 아닌 **`users`** 로 지정한 이유입니다.
    - 부득이 사용해야 한다면: `` @Table(name = "`order`") `` 처럼 백틱으로 이스케이프 처리

- **테이블명 단수형 vs 복수형**
    - **복수형(`users`)**: 테이블을 데이터 집합으로 보는 전통적 DB 관점
    - **단수형(`user`)**: 엔티티 클래스 1개 ↔ 테이블 1개 1:1 매핑을 강조하는 ORM 관점
    - 프로젝트 내에서 **하나의 컨벤션을 정하고 일관되게** 지키는 것이 중요합니다.

- **Boolean 타입 필드 네이밍**
    - `is~`, `has~`, `can~` 접두사를 사용하면 자바빈 표준 명세를 따르며 Lombok·Jackson이 자동 인식합니다.
    - 예: `isActive`, `hasProfileImage`, `canPurchase`
    - `if (user.isActive())`처럼 자연스러운 영어 문장처럼 읽히는 장점이 있습니다.

---

### 기본 키 매핑: `@Id`와 `@GeneratedValue`

- **`@Id`**: 테이블의 기본 키(PK)에 해당하는 필드 표시. 모든 엔티티에 필수입니다.
- **`@GeneratedValue(strategy = ...)`**: PK 값 자동 생성 방식 지정

  | 전략 | 설명 |
                  |---|---|
  | `IDENTITY` | DB가 직접 ID 생성 (PostgreSQL의 `GENERATED ALWAYS AS IDENTITY`). INSERT 후 ID 확인 가능 |
  | `SEQUENCE` | DB 시퀀스 객체를 통해 ID 할당 |
  | `AUTO` | 기본값. 사용 중인 DB Dialect에 맞는 전략을 JPA가 자동 선택 |
  | `UUID` | UUID 타입 PK 자동 생성 (`@GeneratedValue(strategy = GenerationType.UUID)`) |

  ```java
  // IDENTITY 전략 (현재 사용 중)
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  // UUID 전략 (주석 처리된 대안)
  // @Id
  // @GeneratedValue(strategy = GenerationType.UUID)
  // private UUID uuid;
  ```

---

### 필드-컬럼 매핑: `@Column`

```java

@Column(nullable = false, length = 50)   // NOT NULL, VARCHAR(50)
String name;

@Column(nullable = false, unique = true)  // NOT NULL, UNIQUE
String email;

@Column(name = "created_at", nullable = false, updatable = false) // INSERT만 가능, UPDATE 불가
@CreationTimestamp
LocalDateTime createdAt;
```

| 속성                  | 설명                                  |
|---------------------|-------------------------------------|
| `name`              | 매핑할 컬럼명 명시                          |
| `nullable = false`  | NOT NULL 제약조건                       |
| `unique = true`     | UNIQUE 제약조건                         |
| `length`            | VARCHAR 길이 지정                       |
| `updatable = false` | UPDATE SQL에서 해당 컬럼 제외 (생성 시각 등에 유용) |

---

### `@CreationTimestamp` / `@UpdateTimestamp`

Hibernate가 제공하는 편의 기능으로, 별도 코드 없이 시간을 자동 기록합니다.

- **`@CreationTimestamp`**: 엔티티 최초 저장 시 현재 시각 자동 세팅
- **`@UpdateTimestamp`**: 엔티티 수정 시마다 현재 시각 자동 갱신

`updatable = false`와 `@CreationTimestamp`를 함께 쓰면 생성 시각은 **최초 1회만 기록**되어 변경되지 않습니다.

---

### `@DynamicInsert` / `@DynamicUpdate`

```java

@DynamicInsert
@DynamicUpdate
public class User { ...
}
```

- **`@DynamicInsert`**: INSERT SQL 생성 시 `null`이 아닌 필드만 포함
    - DB에 설정된 `DEFAULT` 값을 적용하고 싶을 때 유용 (모든 컬럼을 포함하면 `null`로 덮어쓰게 됨)
- **`@DynamicUpdate`**: UPDATE SQL 생성 시 **변경된 필드만** 포함
    - 불필요한 컬럼 업데이트를 막아 성능에 이점

---

## 5. Lombok 주요 어노테이션 🔧

`User.java`에서 사용된 Lombok 어노테이션을 정리합니다.

### `@Getter`

필드마다 `getName()`, `getEmail()` 등 getter를 수동으로 작성하는 대신, 클래스에 `@Getter` 하나로 모든 필드의 getter를 자동 생성합니다.

```java
// @Getter 없이
public String getName() {
  return name;
}

public String getEmail() {
  return email;
}
// ... 필드마다 반복

// @Getter 사용
@Getter
public class User { ...
} // 모든 getter 자동 생성
```

### `@Setter` 지양하는 이유

`@Setter`는 클래스 레벨에 붙이면 모든 필드를 외부에서 변경할 수 있게 됩니다. 하지만 `id`, `createdAt`, `updatedAt` 처럼 **변경되어선 안 되는
필드**까지 열려버리는 문제가 있습니다. 객체의 불변성을 지키기 위해 `@Setter`는 **지양**하고, 변경이 필요한 경우 명시적인 비즈니스 메서드를 작성하는 것이 권장됩니다.

### `@NoArgsConstructor(access = AccessLevel.PROTECTED)`

- `@NoArgsConstructor`: 파라미터 없는 기본 생성자를 자동 생성합니다.
- JPA는 엔티티를 조회할 때 내부적으로 **기본 생성자**를 사용하므로 필수입니다.
- `access = AccessLevel.PROTECTED`로 설정하는 이유:
    - `public`으로 열어두면 `new User()`처럼 **빈 객체를 외부에서 자유롭게 생성**할 수 있어 불완전한 상태의 객체가 만들어질 위험이 있습니다.
    - `PROTECTED`로 제한하면 JPA(같은 패키지 및 상속 관계)는 사용 가능하지만, 외부에서 직접 호출은 차단됩니다.

### `@Builder`

빌더 패턴을 자동으로 생성합니다. **클래스 레벨이 아닌 생성자 레벨**에 붙이는 이유가 중요합니다.

```java
// 클래스 레벨 @Builder → id, createdAt, updatedAt 등 모든 필드를 빌더로 지정 가능해짐 (위험)
@Builder // ❌ 지양
public class User { ...
}

// 생성자 레벨 @Builder → 생성자에 포함된 필드(name, email, password)만 빌더로 지정 가능
@Builder // ✅ 권장
public User(String name, String email, String password) {
  this.name = name;
  this.email = email;
  this.password = password;
}
```

생성자 레벨에서 사용하면 **초기화 시점에 필요한 필드만 노출**할 수 있어 `id`, `createdAt`, `updatedAt`처럼 자동 관리되는 필드를 외부에서 잘못 설정하는
것을 방지합니다.

```java
// 사용 예시
User user = User.builder()
        .name("홍길동")
        .email("hong@example.com")
        .password("encoded_password")
        .build();
```

### `@FieldDefaults(level = AccessLevel.PRIVATE)`

모든 필드에 `private` 접근 제어자를 자동 적용합니다. 필드마다 `private`을 직접 붙이는 반복 작업을 줄여줍니다.

```java
// @FieldDefaults 없이
private Long id;
private String name;
private String email;

// @FieldDefaults(level = AccessLevel.PRIVATE) 사용
@FieldDefaults(level = AccessLevel.PRIVATE)
public class User {

  Long id;     // → private Long id; 와 동일
  String name; // → private String name; 와 동일
}
```

---

## 6. Spring Data JPA Repository 🛠️

엔티티(Entity)를 통해 실제 데이터베이스 작업을 수행하는 **리포지토리(Repository)** 인터페이스입니다. 데이터 접근 계층(DAO)을 더 쉽고 세련되게 다룰 수
있도록 해주는 핵심 추상화 계층입니다.

### 기본 개념: `JpaRepository` 인터페이스

```java
// UserRepository.java
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

  Optional<User> findByEmail(String email);

  @Query("SELECT u FROM User u WHERE u.name = :name")
  Optional<User> findByName(@Param("name") String name);
}
```

`JpaRepository<T, ID>`를 상속받는 인터페이스를 선언하기만 하면, Spring이 **실행 시점에 동적으로 구현체를 자동 생성**합니다. 개발자는 구현 클래스를 직접
작성하지 않아도 됩니다.

- `T`: 다룰 엔티티 클래스 (`User`)
- `ID`: 엔티티의 PK 타입 (`Long`)

### 왜 구현체를 작성하지 않아도 되는가?

`UserRepository`는 인터페이스이고 구현 클래스가 없는데도 `findByEmail()` 등이 동작합니다. 그 이유는:

1. Spring Data JPA가 애플리케이션 시작 시 `UserRepository` 인터페이스를 스캔합니다.
2. `JpaRepository`를 상속받은 것을 감지하고, **`SimpleJpaRepository`** 를 기반으로 프록시(Proxy) 구현체를 자동 생성합니다.
3. 메서드 이름(`findByEmail`)을 분석하여 적절한 JPQL을 생성해 실행합니다.

즉, 개발자가 작성한 **인터페이스 명세(메서드 시그니처)** 만으로 JPA가 동작하는 코드를 만들어주는 것입니다.

### 주요 기본 제공 메서드 (`JpaRepository` 상속으로 즉시 사용 가능)

| 메서드                 | 설명                             |
|---------------------|--------------------------------|
| `save(S entity)`    | 신규 엔티티는 INSERT, 기존 엔티티는 UPDATE |
| `findById(ID id)`   | PK로 단건 조회. `Optional<T>` 반환    |
| `findAll()`         | 전체 조회. `List<T>` 반환            |
| `count()`           | 총 개수 반환. `long`                |
| `delete(T entity)`  | 엔티티 삭제                         |
| `deleteById(ID id)` | PK로 삭제                         |
| `existsById(ID id)` | PK 존재 여부. `boolean`            |

### `Optional`로 반환하는 이유

`findById()`, `findByEmail()` 등 단건 조회 메서드는 결과를 `Optional<T>`로 반환합니다.

```java
// ❌ Optional 없이 - 조회 결과가 없으면 null 반환 → NullPointerException 위험
User user = userRepository.findByEmail(email); // 위험

// ✅ Optional 사용 - null 가능성을 타입으로 명시 → 안전한 처리 강제
Optional<User> userOpt = userRepository.findByEmail(email);
User user = userOpt.orElseThrow(() -> new RuntimeException("유저 없음"));
```

`Optional`은 Java 8에서 도입된 컨테이너 객체로, **"값이 있을 수도 있고 없을 수도 있다"** 는 사실을 타입으로 명시합니다. 이를 통해 컴파일 시점에 null
처리를 강제하여 런타임 NPE(NullPointerException)를 방지합니다.

### 메서드 이름 기반 쿼리 (Query Method)

정해진 규칙으로 메서드 이름을 지으면 Spring Data JPA가 JPQL을 자동 생성합니다.

**규칙**: `(find/count/delete/exists)By...[And/Or/OrderBy]`

| 키워드                | 예시                              | 생성되는 조건                        |
|--------------------|---------------------------------|--------------------------------|
| `And`              | `findByNameAndEmail`            | `WHERE name = ? AND email = ?` |
| `Or`               | `findByNameOrEmail`             | `WHERE name = ? OR email = ?`  |
| `Containing`       | `findByNameContaining`          | `WHERE name LIKE '%?%'`        |
| `StartingWith`     | `findByNameStartingWith`        | `WHERE name LIKE '?%'`         |
| `GreaterThan`      | `findByAgeGreaterThan`          | `WHERE age > ?`                |
| `After` / `Before` | `findByCreatedAtAfter`          | `WHERE created_at > ?`         |
| `OrderBy`          | `findAllByOrderByCreatedAtDesc` | `ORDER BY created_at DESC`     |
| `Is` / `Equals`    | `findByNameIs`                  | `WHERE name = ?`               |

```java
public interface UserRepository extends JpaRepository<User, Long> {

  // 이메일로 유저 조회 - 구현체 없이 메서드명만으로 동작
  Optional<User> findByEmail(String email);

  // 특정 날짜 이후 가입자, 이름 오름차순 정렬
  List<User> findByCreatedAtAfterOrderByNameAsc(LocalDateTime dateTime);

  // 이름이 같은 유저 수 카운트
  long countByName(String name);
}
```

- **장점**: 간단한 쿼리를 빠르고 직관적으로 작성. 컴파일 시점에 메서드명 검증 가능.
- **단점**: 조건이 복잡해질수록 메서드명이 지나치게 길어져 가독성이 저하됩니다. 그 경우 `@Query`를 사용합니다.

### `@Query`를 이용한 JPQL 커스텀 쿼리

메서드 이름만으로 표현하기 어려운 복잡한 쿼리, JOIN, 서브쿼리 등에 사용합니다.

**JPQL(Java Persistence Query Language)** 은 SQL과 유사하지만, DB 테이블이 아닌 **JPA 엔티티 객체를 대상**으로 하는 쿼리 언어입니다.

```java
// SQL (테이블 대상)
SELECT *
FROM users
WHERE name = 'hong';

// JPQL (엔티티 대상) - 클래스명 User, 필드명 name 사용
SELECT u
FROM User
u WHERE
u.name =:name
```

```java
// UserRepository.java 실제 사용 예시
@Query("SELECT u FROM User u WHERE u.name = :name")
Optional<User> findByName(@Param("name") String name);
```

- **`FROM User u`**: DB 테이블 `users`가 아닌 엔티티 클래스 `User`를 대상으로 합니다.
- **`:name`**: Named Parameter. 쿼리에 바인딩될 변수를 이름으로 지정합니다.
- **`@Param("name")`**: 메서드 파라미터를 쿼리의 `:name`에 매핑합니다. 위치 기반(`?1`)보다 가독성이 높아 권장됩니다.

> ** 지양 방식 **
> - **메서드 이름 쿼리**: 조건 1~2개의 단순 조회 → 가독성과 생산성 최우선
> - **`@Query` JPQL**: 조건이 복잡하거나 JOIN이 필요한 경우 → 메서드명보다 JPQL이 훨씬 명확
> - **Native Query** (`nativeQuery = true`): 특정 DB 함수·힌트 등 JPA로 표현 불가한 경우에만 최후 수단으로 사용. DB 종속성이 생기므로
    남용 금지
