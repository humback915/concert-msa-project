# 01. 스프링 핵심개념 - IoC, DI, AOP

---

## 1. POJO(Plain Old Java Object) — 순수 자바 객체

POJO란 특정 프레임워크의 클래스를 상속하거나 인터페이스를 구현하지 않는 순수 Java 객체를 의미한다.

### Spring이 POJO를 중요시하는 이유

EJB 시대에는 비즈니스 로직을 작성하기 위해 `javax.ejb.SessionBean` 등 컨테이너 종속 클래스를 필수로 상속해야 했다. 이는 다음 문제를 야기했다:

- 프레임워크 교체 시 비즈니스 로직 전체를 다시 작성해야 함
- 단위 테스트(Unit Test)가 컨테이너 없이 불가능
- 코드 재사용성이 극도로 낮음

Spring은 POJO 기반 설계를 채택하여 이 문제를 해결했다.

```java
// EJB 방식 (프레임워크 종속)
public class OrderService extends javax.ejb.SessionBean {
    // 비즈니스 로직이 컨테이너에 종속됨
}

// Spring POJO 방식 (프레임워크 독립)
@Service
public class OrderService {
    // 순수 비즈니스 로직만 존재, 어노테이션은 메타데이터일 뿐
}
```

> **관점**: `@Service`, `@Repository` 등의 어노테이션은 Spring이 관리하는 메타데이터일 뿐, 해당 클래스 자체는 여전히 POJO다. 덕분에 Mock 객체를 이용한 단위 테스트가 가능하고, 비즈니스 로직을 컨테이너 없이 순수 Java로 검증할 수 있다.

---

## 2. Spring을 사용하는 이유

### 2-1. MVC 아키텍처 — 관심사의 분리(Separation of Concerns)

Spring MVC는 레이어를 명확히 분리한다:

| 레이어 | 역할 | 예시 |
|---|---|---|
| Controller | HTTP 요청/응답 처리 | `@RestController` |
| Service | 비즈니스 로직 | `@Service` |
| Repository | 데이터 접근(DB) | `@Repository` |
| Model/Entity | 데이터 구조 정의 | `@Entity` |

```
[Client] → [Controller] → [Service] → [Repository] → [DB]
                              ↕
                           [Model]
```

### 2-2. 팀 개발에서의 이점

- 개발자 역량 편차가 있어도 **동일한 구조와 컨벤션** 보장
- 어느 레이어에서 버그가 발생했는지 빠르게 특정 가능
- 신규 입사자의 온보딩 시간 단축

### 2-3. 비즈니스 로직 집중

인프라 레벨의 공통 관심사(트랜잭션, 보안, 로깅)를 Spring이 처리하므로 개발자는 비즈니스 로직에만 집중할 수 있다.

---

## 3. Spring 역사

```
EJB (1998)
  → 복잡한 설정, 컨테이너 종속, 테스트 어려움

J2EE (2001)
  → 표준화 시도, 여전히 복잡성 높음

Spring Framework (2003, Rod Johnson)
  → POJO 기반, IoC/DI 도입, 경량 컨테이너

Spring Boot (2014)
  → Auto Configuration, 내장 서버(Tomcat), 빠른 개발 환경
```

### Spring Boot가 해결한 것

Spring Framework는 강력하지만 설정이 복잡했다 (XML 기반 Bean 설정, web.xml 등).
Spring Boot는 **Convention over Configuration** 원칙으로 이를 해결:

- `@SpringBootApplication` 하나로 컴포넌트 스캔, Auto Config, 부트스트랩 처리
- 내장 Tomcat/Jetty로 별도 WAS 배포 불필요
- `application.yml`로 환경 설정 일원화
- Actuator로 운영 모니터링 즉시 제공

> **관점**: Spring Boot는 Spring을 대체하는 것이 아니라 Spring 위에서 동작한다. 내부적으로는 동일한 Spring IoC 컨테이너(ApplicationContext)를 사용한다. Auto Configuration은 `spring.factories` (Boot 3.x: `AutoConfiguration.imports`)에 등록된 설정 클래스들이 조건(`@ConditionalOnClass` 등)에 따라 자동 적용되는 방식이다.

---

## 4. Spring 핵심 기술

### 4-1. IoC(Inversion of Control) — 제어의 역전

객체의 생성과 생명주기 관리를 개발자가 아닌 **Spring 컨테이너**가 담당한다.

```java
// IoC 없이 직접 제어
public class OrderService {
    private PaymentService paymentService = new PaymentService(); // 직접 생성
}

// IoC 적용 — 컨테이너가 생성하고 주입
@Service
public class OrderService {
    private final PaymentService paymentService;

    public OrderService(PaymentService paymentService) {
        this.paymentService = paymentService; // 컨테이너가 주입
    }
}
```

**Spring IoC 컨테이너의 핵심 인터페이스:**
- `BeanFactory` — 기본 IoC 컨테이너 (Lazy Loading)
- `ApplicationContext` — BeanFactory 확장, AOP/이벤트/국제화 지원 (일반적으로 이것을 사용)

### 4-2. DI(Dependency Injection) — 의존성 주입

IoC를 구현하는 구체적인 패턴. 3가지 방식이 있다:

```java
// 1. 생성자 주입 (권장) — 불변성 보장, 필수 의존성 명확화, 테스트 용이
@Service
public class OrderService {
    private final PaymentService paymentService;

    public OrderService(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
}

// 2. 세터 주입 — 선택적 의존성에 사용
@Service
public class OrderService {
    private PaymentService paymentService;

    @Autowired
    public void setPaymentService(PaymentService paymentService) {
        this.paymentService = paymentService;
    }
}

// 3. 필드 주입 (지양) — 테스트 어렵고 순환 의존성 탐지 어려움
@Service
public class OrderService {
    @Autowired
    private PaymentService paymentService;
}
```

> **관점**: Spring 공식 문서와 대부분의 아키텍처 가이드에서 **생성자 주입**을 권장한다. 이유는 (1) `final` 필드 사용으로 불변성 보장, (2) 생성 시점에 의존성이 모두 확인됨, (3) 컨테이너 없이 `new`로 직접 생성해 테스트 가능, (4) 순환 의존성을 컴파일/기동 시점에 탐지 가능하기 때문이다.

**Bean Scope:**

| Scope | 설명 | 사용 시나리오 |
|---|---|---|
| `singleton` (기본) | 컨테이너당 1개 인스턴스 | 서비스, 레포지토리 |
| `prototype` | 요청마다 새 인스턴스 | 상태를 가지는 객체 |
| `request` | HTTP 요청당 1개 | 웹 요청 단위 처리 |
| `session` | HTTP 세션당 1개 | 사용자 세션 데이터 |

### 4-3. AOP(Aspect Oriented Programming) — 관점 지향 프로그래밍

비즈니스 로직과 공통 관심사(Cross-Cutting Concerns)를 분리한다.

**공통 관심사 예시:** 트랜잭션 처리, 보안, 로깅, 캐싱, 예외 처리

```java
// AOP 없이 — 모든 서비스 메서드에 로깅/트랜잭션 코드가 중복
public void placeOrder(Order order) {
    log.info("주문 시작");
    transaction.begin();
    try {
        // 비즈니스 로직
        transaction.com3mit();
    } catch (Exception e) {
        transaction.rollback();
    }
    log.info("주문 완료");
}

// AOP 적용 — 비즈니스 로직만 작성, 공통 관심사는 Aspect가 처리
@Transactional
public void placeOrder(Order order) {
    // 비즈니스 로직만
}
```

**AOP 핵심 용어:**

| 용어 | 설명 |
|---|---|
| Aspect | 공통 관심사 모듈 (로깅 Aspect, 트랜잭션 Aspect 등) |
| Advice | 실제 실행될 코드 (`@Before`, `@After`, `@Around` 등) |
| Pointcut | Advice가 적용될 대상 (메서드, 클래스 등) |
| JoinPoint | Advice가 실제 적용되는 실행 지점 |
| Weaving | Aspect를 코드에 적용하는 과정 |

> **관점**: Spring AOP는 **프록시 기반**으로 동작한다. `@Transactional`이 붙은 클래스는 런타임에 프록시 객체가 생성되어 메서드 호출을 가로챈다. 이 때문에 **같은 클래스 내에서 자기 자신의 `@Transactional` 메서드를 호출하면 트랜잭션이 적용되지 않는** 유명한 Self-Invocation 문제가 발생한다.

### 4-4. PSA(Portable Service Abstraction) — 일관된 서비스 추상화

특정 기술(JDBC, JPA, Redis 등)의 구현 세부사항을 추상화하여 일관된 인터페이스를 제공한다.

```java
// 데이터 접근 기술이 JDBC든 JPA든 동일한 인터페이스로 사용 가능
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    // 구현체(H2, MySQL, PostgreSQL)가 바뀌어도 이 코드는 변경 없음
}
```

**PSA 사례:**
- `PlatformTransactionManager` — JDBC, JPA, Hibernate 트랜잭션을 동일하게 처리
- `Cache` 추상화 — EhCache, Redis, Caffeine을 동일한 `@Cacheable`로 사용
- `MessageChannel` — RabbitMQ, Kafka를 동일한 방식으로 통합

---

## 5. 기본 환경 세팅

### 5-1. OpenJDK 21 설치 (macOS / Homebrew)

```bash
brew install openjdk@21
```

**JDK 21을 사용하는 이유:**
- LTS(Long-Term Support) 버전으로 2026년 9월까지 공식 지원
- Virtual Threads(Project Loom) 정식 포함 — 고성능 I/O 처리
- Record, Sealed Class, Pattern Matching 등 현대 Java 문법 안정화

```bash
# 설치 후 버전 확인
java --version
```

### 5-2. Spring Boot 프로젝트 설정

| 항목 | 값 |
|---|---|
| Spring Boot Version | 3.3.x |
| Build Tool | Gradle - Groovy |
| Packaging | Jar |
| Java Version | 21 |

**기본 Dependencies:**

```groovy
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-web'            // Spring Web (MVC + Tomcat)
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'       // Spring Data JPA (ORM)
    implementation 'org.springframework.boot:spring-boot-starter-actuator'       // 운영 모니터링 엔드포인트
    runtimeOnly 'org.postgresql:postgresql'                                       // PostgreSQL JDBC 드라이버
    compileOnly 'org.projectlombok:lombok'                                        // Boilerplate 코드 제거
    annotationProcessor 'org.projectlombok:lombok'
    developmentOnly 'org.springframework.boot:spring-boot-devtools'              // 개발 중 자동 재시작
}
```

> **주의**: `spring-boot-starter-data-jpa`와 `postgresql`을 추가하면 애플리케이션 기동 시 DB 연결을 시도하므로, `application.yml`에 DB 접속 정보가 없으면 기동 실패한다.

**각 Dependency 설명:**

| Dependency | 역할 |
|---|---|
| `spring-boot-starter-web` | Spring MVC + 내장 Tomcat + Jackson(JSON 직렬화) 포함. REST API 개발의 기본 |
| `spring-boot-starter-data-jpa` | JPA(Java Persistence API) + Hibernate ORM + Spring Data 추상화 포함 |
| `spring-boot-starter-actuator` | 운영 환경 모니터링용 HTTP 엔드포인트 자동 제공 |
| `postgresql` (runtimeOnly) | PostgreSQL DB와 통신하는 JDBC 드라이버. 런타임에만 필요 |

---

**Spring Data JPA**

Java 객체(Entity)와 DB 테이블을 매핑(ORM)하여 SQL 없이 데이터를 다룰 수 있게 한다.

- `JpaRepository<Entity, ID>` 인터페이스를 상속하는 것만으로 CRUD + 페이징 + 정렬 메서드가 자동 생성됨
- 메서드 이름 규칙(`findByNameAndAge`)으로 자동으로 쿼리 생성
- `@Entity`, `@Table`, `@Column` 어노테이션으로 객체-테이블 매핑 정의

```java
// Repository 인터페이스 선언만으로 CRUD 완성
public interface UserRepository extends JpaRepository<User, Long> {
    List<User> findByName(String name);  // SELECT * FROM users WHERE name = ?
}
```

---

**PostgreSQL Driver**

애플리케이션과 PostgreSQL DB 사이의 통신 프로토콜을 구현한 JDBC 드라이버다.

- `spring-boot-starter-data-jpa`는 JPA 추상화 계층만 제공하며, 실제 DB 연결에는 각 DB에 맞는 드라이버가 별도로 필요함
- `runtimeOnly`로 선언하는 이유: 컴파일 시에는 JDBC 표준 인터페이스만 사용하고, 실행 시에만 PostgreSQL 구현체가 필요하기 때문
- `application.yml`에서 DB 연결 설정:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/mydb
    username: postgres
    password: password
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update       # create / create-drop / validate / update / none
    show-sql: true           # 실행 SQL 콘솔 출력 (개발용)
```

---

**Spring Boot Actuator**

운영 중인 애플리케이션의 상태를 HTTP 엔드포인트로 실시간 노출한다.

- 별도 코드 없이 기동만 하면 `/actuator` 경로로 관리 엔드포인트가 자동 활성화됨
- 대표 엔드포인트:

| 엔드포인트 | 설명 |
|---|---|
| `GET /actuator/health` | 애플리케이션 및 DB 연결 상태 확인 |
| `GET /actuator/info` | 빌드 정보, 버전 등 커스텀 메타데이터 |
| `GET /actuator/metrics` | JVM 힙, CPU 사용률, HTTP 요청 수 등 |
| `GET /actuator/env` | 현재 적용된 환경 변수 및 설정값 |
| `POST /actuator/loggers/{name}` | 런타임 중 로그 레벨 동적 변경 |

- 보안상 기본적으로 `health`, `info`만 외부 노출되며, 나머지는 `application.yml`에서 명시적으로 활성화해야 함:

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health, info, metrics   # 노출할 엔드포인트 목록
  endpoint:
    health:
      show-details: always               # DB, 디스크 등 세부 상태 표시
```

> **관점**: `spring-boot-starter-web`은 내부적으로 Spring MVC + 내장 Tomcat + Jackson(JSON 직렬화)을 모두 포함한다. 비동기/리액티브 서버가 필요하다면 `spring-boot-starter-webflux`(Netty 기반)로 대체한다.

---

## 6. 스프링 동작 구조

node, python 등은 `npm run` 같은 명령어로 인터프리터 언어가 직접 웹서버로 동작한다.
반면 Java와 Spring 자체에는 웹서버 기능이 없으며, Spring Boot가 **Tomcat과 Servlet을 내장**하여 이를 해결한다.

**요청 흐름:**

```
API Request → Tomcat → Servlet (DispatcherServlet) → Spring Controller
```

### 6-1. 주요 구성 요소

**1. 톰캣 (Tomcat)**
- 웹서버 + 서블릿 컨테이너 역할
- HTTP 요청을 받아들이는 관문

**2. 서블릿 (Servlet) / DispatcherServlet**
- Java 기술로 톰캣으로부터 클라이언트 요청 URL을 처리하는 역할
- 모든 요청이 단 하나의 서블릿(`DispatcherServlet`)으로 집중됨
- 실제 로직을 처리하지 않고, 요청을 Spring 컨테이너에 **위임(dispatch)**
- 기존 정적 파일의 한계를 극복하기 위해 등장하였으며, Java 코드로 동적 웹페이지 생성 가능
- 서버 측에서 실행되는 Java 프로그램 (`web.xml` 역할 담당)

**3. 스프링 컨테이너 (Spring Container)**
- API 엔드포인트를 인식하여 각 Controller로 라우팅

> **참고**: 톰캣 스레드는 HTTP 요청을 처리하는 OS 수준의 스레드이며, Spring 컨테이너 스레드는 Bean의 생명주기를 관리하는 애플리케이션 레벨 스레드다. Spring Boot는 기본적으로 톰캣 스레드풀(default: 200)을 사용한다.

---

## 7. 스프링 디렉토리 구조

```
src
└── main
    ├── java
    │   └── com.example.demo
    │       ├── domain               # 📌 도메인별 패키지
    │       │   └── member
    │       │       ├── controller   # Member 관련 HTTP 요청 처리 (API 엔드포인트)
    │       │       ├── service      # Member 관련 비즈니스 로직 구현
    │       │       ├── dto          # Member 관련 데이터 전송 객체 (Request/Response)
    │       │       ├── entity       # Member DB 테이블과 매핑되는 객체
    │       │       └── repository   # Member DB 접근 로직 (JPA 인터페이스)
    │       │
    │       ├── common               # 📂 여러 도메인에서 공통으로 사용하는 코드
    │       │   └── util             # 유틸리티 클래스 (e.g., 날짜, 암호화 등)
    │       │
    │       └── global               # 🌍 애플리케이션 전역에 적용되는 코드
    │           └── config           # 각종 설정 클래스 (e.g., SecurityConfig)
    │
    └── resources
        ├── db/migration/            # DB 마이그레이션 스크립트 (Flyway, Liquibase)
        ├── application.yml          # 애플리케이션 주요 설정 파일
        └── static/                  # CSS, JS, 이미지 등 정적 리소스
```

### 7-1. 도메인(Domain)이란?

도메인 = 테이블(비즈니스 개념 단위). 비슷한(하위) 도메인끼리 묶어 하나의 패키지로 관리한다.
예: `member`, `order`, `product` 등이 각각 독립된 도메인 패키지를 가짐

### 7-2. 계층형 구조 vs. 도메인형 구조

| 구분 | 계층형 구조 | 도메인형 구조 |
|---|---|---|
| **패키지 기준** | 레이어(controller, service, ...) | 기능/도메인(member, order, ...) |
| **예시** | `controller/MemberController.java` | `domain/member/controller/MemberController.java` |
| **장점** | 구조가 단순하고 파악하기 쉬움 | 도메인 단위 응집도 높음, 팀별 분업에 유리 |
| **단점** | 규모가 커지면 각 레이어 패키지가 비대해짐 | 초기 구조 설계 비용 존재 |
| **적합한 규모** | 소규모 프로젝트 | 중~대규모 프로젝트 (일반적으로 권장) |

---

## 8. @SpringBootApplication

`@SpringBootApplication`은 Spring Boot 애플리케이션의 진입점 클래스에 붙이는 복합 어노테이션이다.

```java
@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
```

내부적으로 다음 세 어노테이션을 합친 것이다:

| 어노테이션 | 역할 |
|---|---|
| `@SpringBootConfiguration` | `@Configuration`의 특수화. 이 클래스가 Bean 설정 클래스임을 명시 |
| `@EnableAutoConfiguration` | `spring.factories` / `AutoConfiguration.imports`에 등록된 설정 클래스를 조건에 따라 자동 적용 |
| `@ComponentScan` | 해당 패키지 이하의 `@Component`, `@Service`, `@Repository`, `@Controller` 등을 자동으로 스캔하여 Bean 등록 |

> **관점**: `@ComponentScan`은 선언된 클래스의 **패키지 기준으로 하위만 스캔**한다. 따라서 메인 클래스는 보통 최상위 패키지(`com.example.demo`)에 위치시켜야 모든 하위 패키지의 Bean이 인식된다.

---

## 9. 환경 세팅 트러블슈팅 — macOS JDK 버전 문제

### 문제 상황

Homebrew로 OpenJDK 21 설치 후 아래 두 가지 문제 발생:
1. `java -version` 실행 시 JDK 25가 출력됨
2. IntelliJ Gradle JVM 경로 지정 시 "JRE, not a JDK" 오류

### 6-1. 설치 경로 확인

```bash
brew --prefix openjdk@21
# 출력: /opt/homebrew/opt/openjdk@21

# 세부 버전 확인
/opt/homebrew/opt/openjdk@21/bin/java -version
# 출력: openjdk version "21.0.10" 2026-01-20
```

### 6-2. 기본 java 명령어가 다른 버전을 가리키는 이유

```bash
which java          # 현재 java 위치 확인
printenv PATH | tr ':' '\n'   # PATH 목록 확인
```

**원인:** PATH에 `/opt/homebrew/opt/openjdk@21/bin`이 없어 `/usr/bin/java` (JDK 25)가 우선 적용됨

### 6-3. IntelliJ Gradle JVM 경로 설정

**오류:**
```
/opt/homebrew/opt/openjdk@21 경로 입력 시
→ "The selected directory points to a JRE, not a JDK."
```

**원인:** Homebrew 설치 JDK는 macOS 번들 구조를 따르므로 한 단계 더 깊이 진입해야 함

**올바른 JDK 경로:**
```
/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
```

**IntelliJ 설정 경로:**
`Settings` → `Build, Execution, Deployment` → `Build Tools` → `Gradle` → `Gradle JVM` → `Add JDK...`

### 6-4. 터미널 기본 java를 JDK 21로 변경

`~/.zshrc`에 아래 내용 추가:

```bash
export PATH="/opt/homebrew/opt/openjdk@21/bin:$PATH"
export JAVA_HOME="/opt/homebrew/opt/openjdk@21"
```

적용 및 확인:

```bash
source ~/.zshrc

java -version
# 출력: openjdk version "21.0.10"

echo $JAVA_HOME
# 출력: /opt/homebrew/opt/openjdk@21
```

### 6-5. Homebrew JDK 디렉토리 구조 참고

```
/opt/homebrew/opt/openjdk@21/
├── bin/          ← PATH에 추가할 경로 (터미널용)
└── libexec/
    └── openjdk.jdk/
        └── Contents/
            └── Home/   ← IntelliJ에서 JDK로 인식하는 경로
                ├── bin/
                ├── lib/
                └── ...
```

---

## 10. JDK 관리 가이드 — 설치된 JDK 확인 및 정리

### 7-1. JDK 확인 및 삭제 명령어

```bash
# 시스템이 인식하는 모든 JDK 목록 확인
/usr/libexec/java_home -V

# 현재 기본 JDK 버전 확인
java -version
```

**JDK 삭제 명령어 (설치 경로에 따라 구분):**

```bash
# 사용자 라이브러리 설치본 (비밀번호 불필요)
rm -rf ~/Library/Java/JavaVirtualMachines/[JDK_폴더_명]

# 시스템 라이브러리 설치본 (관리자 권한 필요)
sudo rm -rf /Library/Java/JavaVirtualMachines/[JDK_폴더_명]
```

### 7-2. 시스템 등록 JDK vs. Homebrew 설치 JDK 비교

| 구분 | 시스템 등록 JDK (Bundled/Package) | Homebrew 설치 JDK (openjdk@21 등) |
| :--- | :--- | :--- |
| **설치 위치** | `/Library/Java/JavaVirtualMachines/` | `/opt/homebrew/opt/openjdk@21/` |
| **관리 주체** | 설치 프로그램 (dmg, pkg) | Homebrew 패키지 관리자 |
| **인식 방식** | `/usr/libexec/java_home`이 자동 인식 | 수동 심볼릭 링크 설정 전까지 자동 인식 안 됨 |
| **특징** | macOS의 표준 설치 방식 | 패키지 업데이트 및 관리가 매우 용이함 |

> **Tip:** Homebrew로 설치한 JDK를 시스템 도구(`java_home`)가 인식하게 하려면 심볼릭 링크를 생성해야 한다.
> ```bash
> sudo ln -sfn /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk-21.jdk
> ```

### 7-3. 사용자 라이브러리 vs. 시스템 라이브러리 비교

macOS에서는 보안 및 관리 편의성을 위해 두 가지 라이브러리 경로를 제공한다.

| 구분 | 사용자 라이브러리 (`~/Library/...`) | 시스템 라이브러리 (`/Library/...`) |
| :--- | :--- | :--- |
| **접근 권한** | 현재 로그인된 사용자만 접근 가능 | 모든 시스템 사용자가 접근 가능 |
| **설치 권한** | 일반 사용자 권한으로 설치/삭제 가능 | `sudo` (관리자 권한) 필수 |
| **보안성** | 사용자별 설정이 독립적이라 비교적 안전함 | 시스템 전체에 영향을 주므로 주의 필요 |
| **사용 시나리오** | 특정 사용자만의 개발 환경 구축 시 | 전역적으로 사용되는 런타임 설치 시 |

### 7-4. 현재 권장 ~/.zshrc 설정 (Homebrew OpenJDK 21 기준)

불필요한 JDK 버전을 정리한 후 아래 환경 변수로 고정하는 것을 권장한다.

```bash
export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
```

> **참고**: Section 6-4의 설정과 달리 `JAVA_HOME`을 `Contents/Home`까지 지정하면 `$JAVA_HOME/bin`만으로 PATH를 구성할 수 있어 더 명확하다.

---

## 참고 자료

- [Spring 공식 문서](https://docs.spring.io/spring-framework/reference/)
- [Spring Boot 공식 문서](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [Spring Initializr](https://start.spring.io/)
