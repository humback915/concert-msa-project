# 02. 스프링부트 환경설정 - Docker, Flyway

---

## 1. Docker 설치 및 PostgreSQL 컨테이너 실행

로컬 머신에 직접 PostgreSQL을 설치하는 대신, Docker를 사용하여 격리되고 일관된 데이터베이스 환경을 구성한다.

### 1-1. Docker Desktop 설치

- 아직 Docker가 설치되지 않았다면 공식 사이트에서 OS에 맞게 설치한다.
- 설치: [https://www.docker.com/products/docker-desktop/](https://www.docker.com/products/docker-desktop/)

### 1-2. PostgreSQL 컨테이너 실행

```bash
docker run --name local-postgres \
  -p 5432:5432 \
  -e POSTGRES_PASSWORD=postgres \
  -e POSTGRES_DB=concert \
  --restart always \
  -d postgres:latest
```

**옵션 설명:**

| 옵션 | 설명 |
|---|---|
| `--name local-postgres` | 컨테이너 이름 지정 |
| `-p 5432:5432` | 로컬 포트 5432 ↔ 컨테이너 포트 5432 연결 |
| `-e POSTGRES_PASSWORD=postgres` | postgres 계정 비밀번호 설정 |
| `-e POSTGRES_DB=concert` | 컨테이너 생성 시 `concert` DB 자동 생성 |
| `--restart always` | Docker 재시작 시 컨테이너 자동 실행 |
| `-d` | 백그라운드(detached) 모드로 실행 |

---

## 2. build.gradle 의존성 추가

PostgreSQL 연동을 위해 아래 두 의존성을 추가한다.

```groovy
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'   // JPA (ORM)
    runtimeOnly 'org.postgresql:postgresql'                                   // PostgreSQL JDBC 드라이버
}
```

---

## 3. application.yml 설정

```yaml
spring:
  application:
    name: lesson

  # 데이터베이스 연결 설정
  datasource:
    url: jdbc:postgresql://localhost:5432/concert
    username: postgres
    password: postgres
    driver-class-name: org.postgresql.Driver

  # JPA 및 Hibernate 설정
  jpa:
    hibernate:
      # ddl-auto: 애플리케이션 실행 시 스키마(테이블) 처리 전략
      # none        : 아무 작업도 하지 않음 (운영 환경 권장)
      # create      : 기존 테이블 삭제 후 다시 생성
      # create-drop : create와 동일하나 종료 시 테이블 삭제
      # update      : 변경된 부분만 반영
      # validate    : 엔티티와 테이블 일치 여부 검증만 수행
      ddl-auto: none
    properties:
      hibernate:
        # PostgreSQL 버전에 맞는 Dialect(방언) 설정
        dialect: org.hibernate.dialect.PostgreSQLDialect

# 로깅 레벨 설정
logging:
  level:
    # Hibernate가 실행하는 SQL 쿼리를 DEBUG 레벨로 출력
    org.hibernate.SQL: DEBUG

# 내장 웹 서버 설정
server:
  port: 8080
```

**ddl-auto 전략 요약:**

| 값 | 동작 | 권장 환경 |
|---|---|---|
| `none` | 스키마 변경 없음 | 운영(Production) |
| `validate` | 엔티티-테이블 불일치 시 기동 실패 | 스테이징 |
| `update` | 변경된 컬럼만 추가 (삭제는 안 함) | 개발 |
| `create` | 기동 시 테이블 재생성 | 개발 초기 |
| `create-drop` | 기동 시 생성, 종료 시 삭제 | 테스트 |

---

## 4. Undertow — 경량 웹 서버로 교체하기

### 4-1. JBoss와 Undertow의 관계

**JBoss**는 Red Hat이 만든 오픈소스 Java EE 애플리케이션 서버다.
과거 엔터프라이즈 Java 환경에서 Tomcat 대신 많이 사용되었으며, 현재는 **WildFly**라는 이름으로 계속 개발되고 있다.

```
JBoss (구버전)
  └→ WildFly (현재 이름, 오픈소스)
       └→ JBoss EAP (Red Hat 상용 버전)
```

**Undertow**는 WildFly(JBoss)의 내장 웹 서버 컴포넌트로 시작했다.
WildFly 8부터 기존 JBoss Web(Tomcat 기반)을 대체하여 내장 서버로 채택되었고,
이후 Spring Boot도 Undertow를 공식 내장 서버 옵션으로 지원하게 되었다.

```
JBoss Web (Tomcat 기반)  →  WildFly 8부터 Undertow로 교체
                                    ↓
                         Spring Boot 내장 서버 옵션으로 채택
```

즉, JBoss/WildFly를 사용해본 경험이 있다면 Undertow는 그 내부에서 실제 HTTP 요청을 처리하던 바로 그 서버다.

### 4-2. Undertow 내부 구조

Undertow는 **XNIO(Extended Non-blocking I/O)** 기반으로 동작한다.

```
클라이언트 요청
     ↓
  XNIO I/O 스레드 (논블로킹, CPU 코어 수 * 2개)
     ↓ (블로킹 작업 발생 시 위임)
  Worker 스레드풀 (실제 요청 처리)
     ↓
  Spring DispatcherServlet
```

| 스레드 종류 | 역할 | 기본 수 |
|---|---|---|
| I/O 스레드 | 네트워크 읽기/쓰기 (논블로킹) | CPU 코어 수 × 2 |
| Worker 스레드 | 실제 요청 처리 (블로킹 허용) | CPU 코어 수 × 8 |

Tomcat은 요청마다 스레드를 할당하는 반면, Undertow는 소수의 I/O 스레드로 대량의 커넥션을 처리하고 블로킹이 필요한 경우에만 Worker 스레드로 넘긴다. 이 구조 덕분에 동시 접속이 많아도 메모리 사용량이 낮게 유지된다.

### 4-3. Tomcat vs Undertow vs JBoss(WildFly) 비교

| 항목 | Tomcat | Undertow | JBoss/WildFly |
|---|---|---|---|
| 제조사 | Apache | Red Hat | Red Hat |
| 분류 | 서블릿 컨테이너 | 서블릿 컨테이너 | 풀스택 앱 서버 |
| I/O 모델 | 스레드 기반 (NIO 옵션) | 논블로킹 XNIO | Undertow 내장 |
| 메모리 사용량 | 보통 | 낮음 | 높음 (EE 스펙 전체 포함) |
| Spring Boot 내장 | 기본값 | 옵션 | 미지원 (외부 배포만 가능) |
| 적합한 환경 | 일반 Spring 서비스 | 고성능 / MSA | 레거시 Java EE 환경 |

> **관점**: JBoss/WildFly는 EJB, JMS, CDI 등 Java EE 스펙 전체를 포함하는 무거운 서버라 Spring Boot 내장 서버로는 사용하지 않는다. 반면 Undertow는 그 핵심 HTTP 처리 엔진만 분리한 것으로, Spring Boot와 궁합이 좋다.

### 4-4. build.gradle 수정

기존 `spring-boot-starter-web`에서 Tomcat을 제외하고 Undertow를 추가한다.

```groovy
dependencies {
    // 기존 Tomcat 의존성 제외
    implementation('org.springframework.boot:spring-boot-starter-web') {
        exclude group: 'org.springframework.boot', module: 'spring-boot-starter-tomcat'
    }
    // Undertow 의존성 추가
    implementation 'org.springframework.boot:spring-boot-starter-undertow'
}
```

실행 로그에서 Undertow가 정상 기동되면 다음과 같이 출력된다:
```
INFO  io.undertow : starting server: Undertow - 2.3.18.Final
INFO  org.xnio    : XNIO version 3.8.16.Final
INFO  org.xnio.nio: XNIO NIO Implementation Version 3.8.16.Final
INFO  org.jboss.threads : JBoss Threads version 3.5.0.Final
```

> **관점**: 대부분의 Spring Boot 프로젝트는 Tomcat으로 충분하다. Undertow 교체는 실제 성능 병목이 확인된 이후에 고려하는 것이 좋다. 잘못된 최적화는 디버깅 복잡도만 높인다.

---

## 5. Swagger UI 설정 (Springdoc)

REST API 명세를 자동으로 생성하고 브라우저에서 직접 테스트할 수 있는 API 문서 도구다.
`springdoc-openapi` 라이브러리가 `@RestController`의 어노테이션을 분석하여 문서를 자동 생성한다.

### 5-1. build.gradle 의존성 추가

```groovy
dependencies {
    implementation 'org.springdoc:springdoc-openapi-starter-webmvc-ui:2.5.0'  // Swagger UI (Springdoc)
}
```

### 5-2. application.yml 설정 추가

```yaml
# Swagger UI 설정 (Springdoc)
springdoc:
  swagger-ui:
    enabled: true
```

### 5-3. Swagger UI 접속

애플리케이션 실행 후 아래 주소로 접속하여 API 문서를 확인한다.

- **URL**: `http://localhost:8080/swagger-ui/index.html`

> **관점**: Swagger UI는 개발/테스트 환경에서만 활성화하는 것이 좋다. 운영 환경에서는 `springdoc.swagger-ui.enabled: false`로 비활성화하거나, Spring Security로 접근을 제한해야 API 스펙이 외부에 노출되지 않는다.

---

## 6. Flyway — 데이터베이스 스키마 버전 관리

**Flyway**는 DB 스키마 변경 이력을 SQL 파일로 코드처럼 관리하고, 애플리케이션 실행 시 정해진 순서에 따라 자동으로 DB에 반영(마이그레이션)하는 도구다.

### 개발 단계에서 Flyway를 사용하지 않는 이유

개발 중에는 테이블 구조가 자주 바뀌므로, 변경할 때마다 버전 SQL 파일을 새로 작성해야 해서 오히려 개발 속도가 느려진다.
대신 `ddl-auto: create` 또는 `update`로 JPA가 테이블을 자동 관리하게 두고, **운영/스테이징 배포 시점**부터 Flyway로 전환하는 것이 일반적인 전략이다.

| 단계 | 전략 |
|---|---|
| 개발 | `ddl-auto: create` or `update` (JPA 자동 관리) |
| 스테이징 / 운영 | `ddl-auto: none` + Flyway 마이그레이션 |

### 6-1. build.gradle 의존성 추가

```groovy
dependencies {
    implementation 'org.flywaydb:flyway-core'
    implementation 'org.flywaydb:flyway-database-postgresql'  // PostgreSQL 전용 드라이버 지원
}
```

### 6-2. 마이그레이션 SQL 파일 작성

Flyway는 **`V<버전>__<설명>.sql`** 형식의 파일명 규칙을 사용한다.
파일은 `src/main/resources/db/migration` 경로에 위치해야 한다.

**파일명 규칙:**

| 구성 요소 | 설명 | 예시 |
|---|---|---|
| `V` | 버전 마이그레이션 prefix (필수) | `V` |
| `<버전>` | 숫자로 된 버전 (증가만 가능) | `1`, `1.1`, `2` |
| `__` | 구분자 (언더스코어 2개) | `__` |
| `<설명>` | 변경 내용 요약 | `init_table` |

- **파일 경로**: `src/main/resources/db/migration/V1__init_table.sql`

```sql
CREATE TABLE example
(
    id   BIGINT GENERATED ALWAYS AS IDENTITY,
    name VARCHAR(255),
    PRIMARY KEY (id)
);
```

### 6-3. application.yml 설정 추가

```yaml
spring:
  flyway:
    enabled: true                        # Flyway 활성화
    locations: classpath:db/migration    # 마이그레이션 파일 위치 지정
```

> **관점**: Flyway는 `flyway_schema_history` 테이블을 자동 생성하여 어떤 SQL 파일이 이미 실행되었는지 기록한다. 한 번 실행된 파일을 수정하면 체크섬 오류가 발생하므로, 기존 파일은 절대 수정하지 않고 새 버전 파일을 추가하는 방식으로만 변경해야 한다.

---

## 7. MapStruct — 객체 매핑 자동화

**MapStruct**는 DTO ↔ Entity 간의 변환 코드를 컴파일 시점에 자동으로 생성하는 라이브러리다.
런타임 리플렉션 없이 순수 Java 코드로 생성되므로 성능이 뛰어나고 타입 안전(type-safe)하다.

### 7-1. build.gradle 의존성 추가

```groovy
dependencies {
    implementation 'org.mapstruct:mapstruct:1.5.5.Final'
    annotationProcessor 'org.mapstruct:mapstruct-processor:1.5.5.Final'
}
```

> **주의**: `mapstruct-processor`는 `annotationProcessor`에서 **Lombok보다 뒤에 선언**해야 한다.
> Lombok이 먼저 `@Getter`, `@Setter` 등의 메서드를 생성한 뒤, MapStruct가 그 메서드를 참조하여 매핑 코드를 생성하기 때문이다.
> 순서가 바뀌면 MapStruct가 Lombok이 만든 메서드를 인식하지 못해 컴파일 오류가 발생한다.

```groovy
// 올바른 annotationProcessor 선언 순서
annotationProcessor 'org.projectlombok:lombok'                  // 1. Lombok이 먼저 메서드 생성
annotationProcessor 'org.mapstruct:mapstruct-processor:1.5.5.Final'  // 2. MapStruct가 그 메서드 참조
```

### 7-2. Mapper 인터페이스 작성 예제

```java
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring") // 구현체를 Spring Bean으로 등록
public interface UserMapper {

    // 필드명이 다를 경우 @Mapping으로 명시적 지정
    @Mapping(source = "email", target = "emailAddress")
    UserDto toDto(UserEntity entity);

    // 필드명이 같다면 @Mapping 없이 자동 변환
    UserEntity toEntity(UserDto dto);
}
```

**주요 어노테이션 설명:**

| 어노테이션 | 설명 |
|---|---|
| `@Mapper(componentModel = "spring")` | 컴파일 시 구현체를 자동 생성하고 Spring Bean으로 등록. `@Autowired`로 주입 가능 |
| `@Mapping(source, target)` | 필드명이 다를 때 매핑 규칙 명시. 필드명이 같으면 생략 가능 |

> **관점**: MapStruct는 컴파일 시 `UserMapperImpl.java`를 자동 생성한다. `build/generated/sources/` 디렉토리에서 실제 생성된 코드를 확인할 수 있으며, 매핑 오류도 런타임이 아닌 **컴파일 시점에 바로 잡을 수 있다**.

---

## 8. Gradle 의존성 구성(Configuration) 이해

`build.gradle`에서 의존성을 추가할 때 사용하는 키워드들은 라이브러리가 빌드 및 실행의 어느 단계에 관여하는지를 결정한다.

### 8-1. 주요 구성 종류 및 차이

| 구성 (Configuration) | 설명 | 주요 특징 및 프로젝트 예시 |
| :--- | :--- | :--- |
| **`implementation`** | **컴파일 및 실행** 시 모두 필요 | 가장 일반적인 설정. <br> 예: `spring-boot-starter-web`, `springdoc-openapi` |
| **`compileOnly`** | **컴파일 시에만** 필요 | 실행(Runtime) 시에는 불필요하여 결과물 용량을 줄임. <br> 예: `lombok` (코드 생성 후 실행 시엔 불필요) |
| **`runtimeOnly`** | **실행 시에만** 필요 | 코드상에서 직접 호출하지 않는 라이브러리. <br> 예: `postgresql` JDBC 드라이버 (리플렉션 로드용) |
| **`annotationProcessor`** | **컴파일 시 코드 생성** 도구 | 어노테이션을 분석하여 새로운 Java 파일을 자동 생성. <br> 예: `lombok`, `mapstruct-processor` |
| **`testImplementation`** | **테스트 코드 빌드/실행** 전용 | 운영 빌드(JAR)에는 포함되지 않음. <br> 예: `spring-boot-starter-test` (JUnit, Mockito) |
| **`developmentOnly`** | **로컬 개발 환경** 전용 | 개발 중에만 활성화되며 배포 시 제외됨. <br> 예: `spring-boot-devtools` |

### 8-2. implementation vs annotationProcessor 결정적 차이

*   **`implementation`**: 내 코드에서 직접 클래스를 호출하여 사용하는 **부품** (라이브러리 그 자체).
*   **`annotationProcessor`**: 내 코드를 읽고 복잡한 반복 코드를 대신 작성해 주는 **자동화 도구(로봇)**.

> **주의 (선언 순서)**: `annotationProcessor` 간에도 순서가 중요하다. 특히 **Lombok**이 먼저 메서드(Getter/Setter)를 생성해야 **MapStruct**가 이를 인식하여 매핑 코드를 짤 수 있으므로, 반드시 Lombok을 먼저 선언해야 한다.
