# 19. MSA, 마이크로서비스 아키텍처

---

## Day 01: MSA 이해 및 도입 전략

### 1. MSA vs Monolithic 아키텍처

#### Monolithic(모놀리틱) 아키텍처

모든 기능(비즈니스 로직, 데이터베이스 액세스, UI 등)이 **하나의 거대한 코드베이스에 통합**되어 있는 전통적인 방식.

```
클라이언트 → 하나의 거대한 애플리케이션 서버
                ├── Presentation Layer (UI 렌더링, HTTP 요청 처리)
                ├── Business Logic Layer
                │   ├── 사용자 모듈 (회원/인증)
                │   ├── 상품 모듈 (목록/재고)
                │   ├── 주문 모듈 (생성/처리)
                │   └── 결제 모듈 (결제/환불)
                └── Data Access Layer (ORM, 쿼리, 트랜잭션)
                        └── 하나의 공유 데이터베이스
```

**특징:**
- 단일 코드베이스: 모든 서비스 로직이 하나의 프로젝트 안에 묶임
- 단일 배포 단위: 수정 사항이 생기면 전체 시스템을 다시 빌드하고 통째로 배포
- 강한 결합도(Tight Coupling): 한 곳의 변경이 다른 곳에 영향

**장점:**
- 단순한 개발 및 배포 (초기 구조가 단순, 배포 파이프라인이 단순)
- 빠른 초기 개발 (Time-to-Market에 유리)
- 쉬운 디버깅 및 테스트 (로컬 환경에서 전체 시스템 구동이 쉬움)

**단점:**
- 확장성의 한계: 특정 기능만 확장하고 싶어도 시스템 전체를 스케일아웃해야 함
- 배포 부담 극대화: 사소한 코드 수정에도 전체 시스템 재배포 필요
- 기술 부채 및 종속성: 한 번 결정한 언어/프레임워크를 바꾸기 불가능에 가까움

#### MSA(Microservices Architecture)

거대한 애플리케이션을 **비즈니스 기능 단위로 쪼개어, 독립적으로 운영되는 작은 서비스(Microservice)들의 집합**으로 구성하는 아키텍처.

```
클라이언트 → API 게이트웨이 (인증/라우팅/로드밸런싱)
                ├── 사용자 서비스 (회원/인증)
                ├── 상품 서비스 (목록/재고)
                ├── 주문 서비스 (생성/처리)
                ├── 결제 서비스 (결제/환불)
                └── 알림 서비스 (이메일/푸시)
                        │
                   메시지 큐 (Message Broker) — 비동기 이벤트 발행/구독
                        │
                ├── 사용자 DB (PostgreSQL)
                ├── 상품 DB (MongoDB)
                ├── 주문 DB (MySQL)
                ├── 결제 DB (PostgreSQL)
                └── 캐시/큐 (Redis)
```

**특징:**
- 독립된 서비스 운영: 각 서비스는 자체 데이터베이스를 가지며 완전히 독립적으로 구동
- 폴리글랏(Polyglot) 구조: 서비스 특성에 맞게 서로 다른 언어, 프레임워크, DB 선택 가능
- API 기반 통신: 서비스 간 호출은 HTTP/REST, gRPC, 메시지 큐 등을 통해 이루어짐

**장점:**
- 독립적 배포 및 확장(Scalability): 특정 서비스만 따로 실시간 배포 가능
- 장애 격리(Fault Isolation): 특정 서비스에 장애가 발생해도 다른 서비스는 정상 작동
- 조직의 유연성: 팀별로 특정 서비스를 전담 (Conway's Law 적용)

**단점:**
- 복잡한 시스템 관리: 모니터링, 로깅, 분산 추적의 난이도가 기하급수적으로 증가
- 데이터 일관성(Data Consistency) 확보의 어려움: ACID 트랜잭션 사용 불가, Saga 패턴 필요
- 네트워크 오버헤드: 내부 메모리 호출이 네트워크 통신으로 바뀌면서 지연 시간 증가

#### MSA vs Monolithic 비교

| 비교 항목 | Monolithic (모놀리틱) | MSA (마이크로서비스) |
|---|---|---|
| 코드베이스 | 단일 (Single Repository) | 서비스별 분리 (Multi Repository) |
| 데이터베이스 | 단일 데이터베이스 중심 | 서비스별 독립 데이터베이스 (Database-per-service) |
| 배포 단위 | 전체 시스템 통째로 배포 | 서비스별 개별 배포 가능 |
| 장애 영향 | 단일 장애점(SPoF), 전체 마비 가능 | 장애가 발생한 서비스만 격리 및 차단 |
| 기술 스택 | 단일 기술 스택에 종속됨 | 서비스별 최적의 기술 스택 도입 가능 |
| 추천 규모 | 초기 스타트업, 소규모 프로젝트 | 대규모 트래픽, 복잡한 비즈니스, 대형 개발 조직 |

---

### 2. (확장성/유지보수성/복잡성)으로 보는 아키텍처 비교

#### 확장성 (Scalability)

- **모놀리틱: 수직적 확장(Scale-up) 중심** — 트래픽이 증가하면 서버의 CPU, RAM을 업그레이드하거나 전체 인스턴스를 통째로 복제
- **MSA: 수평적 확장(Scale-out) 중심** — 필요한 특정 서비스만 독립적으로 서버 대수를 늘리는 수평적 확장(Horizontal Scaling) 가능. 블랙 프라이데이에 '주문/결제 서비스'만 10배로 오토스케일링 가능

#### 유지보수성 (Maintainability)

- **모놀리틱: 거대해지는 코드베이스와 높은 결합도** — 변경의 연쇄 영향(Side Effect), 회귀 테스트(Regression Test) 필요
- **MSA: 느슨한 결합과 독립적인 진화** — 각 서비스의 코드량이 제한적이고 목적이 명확. 해당 서비스만 단 몇 분 만에 빌드하고 배포 가능

#### 복잡성 (Complexity)

- **모놀리틱: 선(先)단순 후(後)복잡** — 초기에는 단순하지만 서비스 성장 시 내부 복잡성이 기하급수적으로 증가
- **MSA: 선(先)복잡 후(後)안정(운영 복잡성 고조)** — 초기 구축의 높은 장벽 (서비스 간 통신 규칙, 분산 데이터베이스 설계, CI/CD 배포 파이프라인 등)

#### 무엇을 선택해야 하는가?

- **모놀리틱이 유리한 상황:** 비즈니스 모델이 아직 검증되지 않아 빠르게 피벗해야 하는 초기 스타트업. DevOps 인력이 부족한 팀.
- **MSA가 유리한 상황:** 서비스 규모가 커져 개발자가 수십~수백 명에 달하고 팀 간의 간섭 없이 독립적으로 개발하고 싶을 때. 트래픽 변동성이 극심한 경우.

---

### 3. MSA 도입 시 필수 고려사항

#### 1) 조직 문화와 역량 (Conway's Law & DevOps)

> "시스템의 구조는 그 시스템을 설계하는 조직의 소통 구조를 반영한다." (콘웨이의 법칙)

- DevOps 및 CI/CD 문화의 필수화: 자동화된 빌드/테스트/배포 시스템(CI/CD Pipeline)이 필수
- 교차 기능 팀(Cross-functional Team): 기획자, 프론트엔드, 백엔드, 인프라 엔지니어가 하나의 마이크로서비스를 온전히 책임

#### 2) 서비스 경계 정의 (Bounded Context)

- **도메인 주도 설계 (DDD):** Bounded Context(제한된 맥락) 개념을 활용하여 업무 경계가 명확한 단위로 서비스를 분리
- **잘못된 분리의 위험성:** 경계를 모호하게 나누면 A, B, C 서비스를 동시에 수정하고 동시 배포해야 하는 '분산 모놀리틱(Distributed Monolithic)'의 재앙

#### 3) 분산 데이터 관리와 데이터 일관성

- **Database-per-service:** 각 마이크로서비스는 자신만의 전용 데이터베이스를 보유
- **분산 트랜잭션의 해결:** 비동기 메시징을 활용해 최종적인 데이터 일관성을 맞추는 **Saga 패턴** 또는 **Event Sourcing** 필요

#### 4) 관찰 가능성 (Monitoring & Logging)

- **분산 트레이싱:** Zipkin, Jaeger 등을 활용한 Trace ID 추적
- **중앙 집중형 로깅 및 메트릭:** ELK 스택, Grafana Loki, Prometheus + Grafana

#### 5) 네트워크 인프라와 통신 복잡성

- **서비스 디스커버리 및 라우팅:** Service Discovery + API Gateway
- **장애 전파 방지 (Circuit Breaker):** 특정 서비스 다운 시 연쇄 장애를 막는 서킷 브레이커 패턴

#### 6) 서비스 간 통신 보안 (Security)

- **종단 간 보안:** API 게이트웨이를 통한 JWT / OAuth2.0 인증/인가
- **내부 통신 보안:** mTLS, mutual TLS를 적용하여 Zero Trust 보안 모델 고려

---

### 4. MSA 성공/실패 사례 분석 및 전환 전략

#### 성공 사례

**Netflix (글로벌 고가용성의 아이콘)**
- 배경: 2008년 거대한 모놀리틱 DB 장애로 3일간 DVD 배송 서비스 마비
- 결과: 수천 개의 마이크로서비스로 분할. Zuul, Eureka, Hystrix 등 오픈소스가 Spring Cloud의 표준이 됨

**쿠팡**
- 배경: 단일 모놀리틱에서 트래픽 급증 시마다 서비스 전체 마비
- 결과: 도메인별(주문, 결제, 검색, 로켓배송 등)로 수백 개의 마이크로서비스로 분리. 하루에도 수천 번씩 무중단 배포

**배달의민족 (우아한형제들)**
- 배경: '치킨 할인 이벤트' 등 특정 시간에 주문이 폭발할 때 모놀리틱 시스템 전체 다운
- 결과: 가게/메뉴, 주문, 결제 등 핵심 도메인을 단계적으로 MSA로 전환. CQRS 패턴으로 '전시/조회'와 '주문/결제' 영역 분리

**카카오 이모티콘**
- 배경: 이모티콘 구매 및 초당 트래픽 급증으로 기존 시스템 확장 한계
- 결과: 이모티콘 서비스 내부의 전시, 구매, 다운로드 등의 기능을 독립적인 마이크로서비스로 분리

#### 실패 사례와 원인 분석

**Netflix의 초기 시행착오 (의존성 및 일관성 지옥)**
- 문제: 서비스 간 의존성 구조를 명확히 정의하지 못해 A 서비스의 장애가 도미노처럼 전파
- 극복: 강력한 DevOps 문화 정착, 자동화 파이프라인, API 게이트웨이 도입

**Gilt Groupe (네트워크 레이턴시 문제)**
- 문제: 시스템을 너무 잘게 쪼갠 나머지(Over-engineering) 수십 번의 네트워크 호출(IPC) 발생
- 극복: 불필요한 호출을 통폐합하고 캐싱(Caching) 전략을 적극 활용

**SoundCloud (데이터 일관성 파괴)**
- 문제: Database-per-service를 무리하게 적용하여 비즈니스 트랜잭션의 신뢰성 상실
- 극복: **결과적 일관성(Eventual Consistency)** 메커니즘과 이벤트 기반 아키텍처 도입

#### 실패를 막는 MSA 3대 성공 전략

1. **점진적 전환전략 (Strangler Fig Pattern):** 모놀리틱 시스템을 그대로 둔 채 특정 기능 하나씩 떼어내어 마이크로서비스로 전환하고 API 게이트웨이로 라우팅
2. **비즈니스 가치 중심의 우선순위 선정:** 트래픽 변동성이 극심한 서비스, 비즈니스 요구사항이 자주 바뀌는 서비스부터 전환
3. **극단적인 자동화 (Automation Or Die):** CI/CD 자동화, IaC(Infrastructure as Code), 통합 모니터링 시스템 구축

---

### 5. 분산 시스템의 데이터 일관성 제어 전략

#### 분산 DB 환경의 도전 과제

**모놀리틱의 전통적인 ACID 트랜잭션:**
- 주문 생성, 결제 처리, 재고 차감이 하나의 데이터베이스 안에서 수행. 실패 시 완벽히 롤백(Rollback)

**MSA 분산 DB 환경의 한계:**
- 주문(DB 1), 결제(DB 2), 재고(DB 3)가 모두 다른 서버에 격리
- 2PC(Two-Phase Commit)는 글로벌 락(Lock), 성능 저하, 단일 장애점(SPoF) 문제 발생

**해결책: 최종적 일관성 (Eventual Consistency)**
- "지금 당장은 서비스 간 데이터가 불일치할 수 있어도, 시간이 지나면 결국 완벽히 일관성이 맞춰진다"는 패러다임 → **Saga 패턴**

#### Saga 패턴의 메커니즘과 보상 트랜잭션

각 서비스가 독립된 로컬 트랜잭션을 실행하고, 완료되면 다음 서비스를 트리거하는 이벤트를 발행하는 **연쇄적인 트랜잭션 시퀀스**.

**보상 트랜잭션 (Compensating Transaction):** 중간 단계에서 에러가 발생하면, 앞서 성공했던 단계들의 데이터를 원상복구하는 **역방향 트랜잭션(환불, 주문 취소 상태 변경 등)**을 명시적으로 실행.

```java
// Order Service (주문 생성 및 이벤트 발행)
@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void createOrder(Order order) {
        // 1. 주문 저장 (로컬 트랜잭션 성공)
        orderRepository.save(order);
        // 2. 주문 완료 이벤트 발행 (다음 서비스인 결제 트리거)
        eventPublisher.publishEvent(new OrderCreatedEvent(this, order));
    }
}

// Payment Service (이벤트 구독 및 예외 처리)
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final ApplicationEventPublisher eventPublisher;

    @EventListener
    public void handleOrderCreated(OrderCreatedEvent event) {
        try {
            processPayment(event.getOrder());
            // 성공 시 결제 완료 이벤트 발행
            eventPublisher.publishEvent(new PaymentSuccessEvent(this, event.getOrder()));
        } catch (Exception e) {
            // 실패 시 결제 실패 이벤트 발행 → Order 측에서 '보상 트랜잭션(주문 취소)' 실행
            eventPublisher.publishEvent(new PaymentFailedEvent(this, event.getOrder()));
        }
    }
}
```

#### Saga 패턴 구현 방식 비교

**1. Choreography (코레오그래피 / 안무형) Saga**

중앙 제어자 없이, 각 서비스가 이벤트를 발행(Publish)하고 서로 구독(Subscribe)하여 자율적으로 움직이는 방식.

```
Kafka (Message Broker)
├── Order Service: 주문 저장 후 OrderCreated 발행
├── Payment Service: 결제 처리 후 PaymentSuccess 발행
└── Inventory Service: 재고 차감 후 StockReduced 발행

[결제 실패 시 — 보상 트랜잭션]
├── Payment Service: PaymentFailed 발행
└── Order Service: 주문 취소 (보상)
```

| | 장점 | 단점 |
|---|---|---|
| Choreography | 느슨한 결합, 단순한 초기 구조 | 비즈니스 흐름 파악의 어려움, 추적(Tracing) 어려움 |

**2. Orchestration (오케스트레이션 / 지휘형) Saga**

중앙에 'Orchestrator(오케스트레이터)'라는 지휘자 서비스를 두고, 각 마이크로서비스에게 순서대로 작업을 지시하고 제어.

```
Saga Orchestrator (워크플로우 정의, 순서 지시, 보상 제어)
├── Order Service: 주문 생성/취소
├── Payment Service: 결제 처리/환불
└── Inventory Service: 재고 차감/복구

[결제 실패 시 — 오케스트레이터가 역순으로 보상 지시]
```

| | 장점 | 단점 |
|---|---|---|
| Orchestration | 중앙 집중식 워크플로우 관리, 복잡한 시나리오 제어 | 중앙 집중식 의존성, 오케스트레이터 다운 시 전체 프로세스 중단 리스크 |

---

### 6. MSA 설계 및 도메인 분해 실습

#### 기존 모놀리틱 애플리케이션 구현

기존 시스템은 모든 도메인(User, Product, Order)이 하나의 프로젝트 구조 안에 패키지 형태로만 분리되어 있음.

```
.
├── Dockerfile
├── build.gradle
├── docker-compose.yml
├── settings.gradle
└── src/main/
    ├── java/com/example/ecommerce/
    │   ├── EcommerceApplication.java
    │   ├── controller/
    │   │   ├── OrderController.java
    │   │   ├── ProductController.java
    │   │   └── UserController.java
    │   ├── model/
    │   │   ├── Order.java, OrderItem.java, Product.java, User.java
    │   ├── entity/
    │   │   ├── Order.java, OrderItem.java, Product.java, User.java
    │   ├── repository/
    │   │   ├── OrderRepository.java, ProductRepository.java, UserRepository.java
    │   └── service/
    │       ├── OrderService.java, ProductService.java, UserService.java
    └── resources/
        └── application.yml
```

**현재 모놀리틱 시스템의 문제점:**
1. **강한 코드 결합도:** OrderService가 UserRepository나 ProductRepository를 직접 참조
2. **데이터베이스 단일점 장애:** 모든 도메인이 하나의 MySQL DB에 Join 쿼리로 묶여 있음
3. **통배포의 굴레:** 단순 오타 수정에도 전체 프로젝트를 다시 빌드하고 재배포 필요

#### MSA로의 전환 설계 (Target Architecture)

- **데이터베이스 분리:** `ecommerce_user`, `ecommerce_product`, `ecommerce_order` 3개의 물리적 DB로 분리
- **비동기 통신 (Kafka 메시지 큐):** Event Sourcing 및 Saga 패턴 적용
- **동기 통신 (REST API):** FeignClient 또는 WebClient를 통한 서비스 간 API 호출

#### 분리된 MSA 프로젝트 구조

| 서비스 | 역할 | 포트 |
|---|---|---|
| **User Service** | 회원 가입, 로그인, 유저 정보 관리 | 8081 |
| **Product Service** | 상품 등록, 카탈로그 조회, 재고 수량 관리 | 8082 |
| **Order Service** | 주문 생성, 주문 이력 관리 (상품/유저 정보는 8081, 8082로 통신하여 검증) | 8083 |

각 서비스는 완전히 독립적인 Spring Boot 애플리케이션으로 분리되며, 각자의 `application.properties` 설정 파일을 가짐.

---

## Day 02: MSA 도메인 설계 실습

### 1. DDD(Domain-Driven Design)의 핵심 개념

DDD는 기술(프레임워크, DB 구조) 중심이 아닌, **비즈니스 문제 영역(도메인)**에 집중하여 설계하는 방법론.

**4대 핵심 키워드:**

| 키워드 | 설명 |
|---|---|
| **도메인 (Domain)** | 소프트웨어로 해결하고자 하는 비즈니스 활동의 전체 영역 (예: 이커머스/배달 비즈니스 전체) |
| **서브도메인 (Subdomain)** | 거대한 도메인을 기능별로 세분화한 하위 문제 영역 |
| **모델 (Model)** | 비즈니스 규칙을 해결하기 위해 개념적으로 추상화한 구조 |
| **유비쿼터스 언어 (Ubiquitous Language)** | 기획자, 도메인 전문가, 개발자가 프로젝트 전반에서 공통으로 사용하는 표준화된 업무 용어 |

**서브도메인 3가지:**
- **핵심 서브도메인(Core):** 비즈니스의 차별점이자 가장 중요한 영역 (예: 배달 앱의 주문/매칭 로직)
- **지원 서브도메인(Supporting):** 핵심을 돕는 부가 기능 (예: 리뷰 작성, 게시판 관리)
- **일반 서브도메인(Generic):** 필수적이지만 외부 솔루션 대체가 가능한 영역 (예: 인증/결제, 이메일 발송)

#### 왜 MSA 설계에 DDD가 필수적일까?

1. **서비스 간 경계(Bounded Context)의 명확화:** 비즈니스 맥락에 따라 완벽히 격리된 경계인 바운디드 컨텍스트를 설정 → 이 경계선이 그대로 **마이크로서비스의 배포 단위**가 됨
2. **도메인 지식과 소프트웨어 엔티티(Entity)의 일치:** 비즈니스 규칙(도메인)을 먼저 정의하고 그 개념 그대로 소프트웨어 객체(Entity, Aggregate)를 설계

#### DDD와 MSA의 구조적 관계

| DDD 설계 개념 | MSA 아키텍처 구현 | 설명 |
|---|---|---|
| 도메인 (Domain) | 전체 애플리케이션 시스템 | 기업이 제공하는 거대한 전체 서비스 |
| 바운디드 컨텍스트 (Bounded Context) | 개별 마이크로서비스 (Microservice) | 유비쿼터스 언어가 통용되는 독립된 경계 |
| 애그리거트 (Aggregate) | 서비스 내부의 도메인 결합 단위 | 함께 생성되고 수정되어야 하는 데이터와 로직의 최소 묶음 |

---

### 2. DDD, TDD, BDD 입체 분석

| 구분 | DDD | TDD | BDD |
|---|---|---|---|
| 초점 (Focus) | 비즈니스 도메인과 소프트웨어 구조 설계 | 테스트 기반의 코드 품질 및 구현 | 사용자 요구사항과 시스템의 행동 |
| 목표 (Goal) | 복잡한 비즈니스 규칙을 정확히 반영 | 결함(버그) 방지 및 리팩토링 안정성 확보 | 기획자-개발자-QA 간의 의해 없는 검증 가능성 |
| 핵심 원칙 | 바운디드 컨텍스트, 애그리거트, 엔티티 | Red-Green-Refactor 사이클 | Given-When-Then 패턴 |
| 도구 예시 | 도메인 모델 다이어그램, 이벤트 스토밍 | JUnit, Pytest, Mocha, Jest | Cucumber, SpecFlow, Behave |

**DDD:** "코드가 비즈니스를 배신하지 않게 만든다." — 비즈니스 흐름을 분석하며 서비스의 경계를 나누고 데이터의 묶음(Aggregate)을 정의

**TDD:** "내 코드에 대한 확신을 갖는다." — 코드를 짜기 전에 실패하는 테스트 코드를 먼저 작성하고(Red), 이를 겨우 통과하는 미완성 코드를 짠 뒤(Green), 다듬는(Refactor) 사이클을 반복

**BDD:** "기획서 검 테스트 시나리오" — 기획자가 쓴 시나리오 문장이 그대로 자동화 테스트 스크립트로 실행
```
Given (조건): 사용자가 장바구니에 1,000원짜리 상품을 담았을 때
When  (행동): 구매 페이지에서 '30% 할인 쿠폰'을 적용하면
Then  (결과): 최종 결제 금액은 700원으로 계산되어야 한다
```

---

### 3. 전략적 설계(Strategic)와 전술적 설계(Tactical)

| 구분 | 전략적 설계 (Strategic Design) | 전술적 설계 (Tactical Design) |
|---|---|---|
| 비유 | 도시 계획 (지도 그리기) | 건축 인테리어 (방 꾸미기) |
| 목적 | 도메인의 큰 그림을 보고 경계와 관계를 정의 | 정의된 경계 안의 비즈니스 로직을 코드로 구체화 |
| 핵심 개념 | 바운디드 컨텍스트, 컨텍스트 매핑, 서브도메인 | 엔티티(Entity), 밸류 오브젝트(VO), 애그리거트, 리포지토리 |
| MSA 연관성 | 직접적인 일치 (바운디드 컨텍스트 = 하나의 서비스) | 간접적 (서비스 내부의 컴포넌트 설계 구조) |

#### Bounded Context (바운디드 컨텍스트)

도메인 모델이 물리적으로 적용되는 '최종 한계 경계선'. 이 경계 안에서는 유비쿼터스 언어가 단 하나의 명확한 의미로만 해석.

**'상품(Product)' 용어로 보는 바운디드 컨텍스트의 예시:**

| 컨텍스트 | 중요한 정보 | 독립된 모델 |
|---|---|---|
| 전시 컨텍스트 (Catalog Service) | 상품명, 이미지, 설명, 할인가 | `DisplayProduct { id, name, description, price, discountPrice }` |
| 재고 컨텍스트 (Inventory Service) | 바코드 번호, 창고 내 실제 수량 | `InventoryProduct { id, barcode, stockQuantity, warehouseZone }` |
| 배송 컨텍스트 (Delivery Service) | 무게, 부피, 파손 주의 여부 | `DeliveryProduct { id, weight, volume, isFragile }` |

각 컨텍스트의 상품 모델들은 각각 **자기만의 독립된 DB 테이블**을 가짐:
- `catalog_db.display_product`
- `inventory_db.inventory_product`
- `delivery_db.delivery_product`

#### Context Mapping (컨텍스트 매핑)

분리된 컨텍스트들이 서로 어떤 관계를 맺고 데이터를 주고받는지(의존성)를 선으로 연결해 지도로 나타낸 것.

```
[User Context] ←——→ [Order Context]
       ↑                    ↑
       |                    |
[Product Context] ←—— [Delivery Context]
```

- **업스트림(Upstream, 상류):** 데이터를 제공하는 주도권을 가진 서비스
- **다운스트림(Downstream, 하류):** 그 데이터를 받아 영향을 받는 서비스
- 예: Product = Upstream / Delivery = Downstream

---

### 4. 전술적 설계의 핵심 요소

#### 1) 엔티티(Entity)와 밸류 오브젝트(Value Object)

**Entity (엔티티): 식별자로 살아 움직이는 객체**
- 속성이 바뀌더라도 고유한 식별자(ID)를 통해 추적 및 구별이 가능한 객체
- 생명주기(Lifecycle)를 가짐. 상태 변경은 setter가 아니라 비즈니스 의도가 드러나는 메서드를 통해 변경

```java
@Entity
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String orderNumber;
    private LocalDateTime orderDate;
    private OrderStatus status;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderItem> orderItems;

    @Embedded
    private Money totalAmount;  // Value Object

    // Domain Event 발행 예시
    public void complete() {
        this.status = OrderStatus.COMPLETED;
        DomainEventPublisher.publish(new OrderCompletedEvent(this));
    }
}
```

**Value Object (밸류 오브젝트): 값 그 자체를 나타내는 불변 객체**
- 식별자가 없으며, 속성(값) 구조 자체가 정체성인 객체
- 불변성(Immutability): 수정하고 싶다면 새로운 VO 객체를 생성해서 통째로 교체
- `equals()`와 `hashCode()` 메서드를 반드시 재정의(Override)

```java
@Embeddable
public class Money {
    private BigDecimal amount;
    private String currency;

    public Money add(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currency mismatch");
        }
        return new Money(this.amount.add(other.amount), this.currency);
    }
}
```

#### 2) 어그리게이트(Aggregate)와 리포지토리(Repository)

**Aggregate (애그리거트): 도메인 결합도와 트랜잭션의 단위**

관련된 엔티티와 밸류 오브젝트들을 **하나의 논리적 묶음으로 통합한 단위.**

```
┌──────────────────────────────────────────┐
│ [Aggregate: Order]                        │
│                                           │
│   ★ Root Entity: Order (주문)             │
│       ├── Child Entity: OrderItem (주문 상품 목록) │
│       └── Value Object: ShippingAddress (배송지 주소) │
└──────────────────────────────────────────┘
```

- **애그리거트 루트 (Aggregate Root):** 외부 객체는 오직 이 '루트(Root)'를 통해서만 내부 요소에 접근
- **데이터 일관성 제약 규칙:** 외부에서 주문 상품(OrderItem)의 수량을 변경하고 싶을 때, 반드시 **대표자인 `Order(Root)` 엔티티의 메서드를 호출**

**Repository (리포지토리): 애그리거트 영속성 관리 인터페이스**
- 리포지토리는 반드시 **애그리거트 루트(Aggregate Root) 단위로만 존재**
- `OrderRepository`는 존재해야 하지만, `OrderItemRepository`나 `ShippingAddressRepository`는 만들면 안 됨

#### 3) 도메인 서비스 (Domain Service)

특정 엔티티나 밸류 오브젝트 하나의 책임으로 돌리기 모호한 **여러 도메인 간의 복합적인 비즈니스 로직을 처리하는 무상태(Stateless) 서비스.**

- 예시: 복합 할인 계산 — 회원의 등급 정보(User), 상품의 쿠폰 정보(Product), 현재 장바구니 상태(Order)를 모두 조합해서 최종 원화 가격을 계산해야 할 때 → `AmountCalculationService`

---

### 5. Event Storming을 활용한 e-commerce 도메인 설계

비즈니스 도메인을 분석하고 모델링하는 **협업 기반 방식.** 포스트 잇, Miro 와 같은 도구를 활용하여 **비즈니스 이벤트 중심으로 시스템을 설계.**

#### Event Storming 구성요소 및 색상

| 구성요소 | 색상 | 설명 |
|---|---|---|
| **Domain Event** | 주황색 | 과거 시제로 표현되는 비즈니스 이벤트 (예: "주문이 생성됨") |
| **Command** | 파란색 | 이벤트를 발생시키는 사용자 행동/명령 (예: "상품 주문하기") |
| **Aggregate** | 노란색 | 연관된 비즈니스 규칙을 포함하는 객체 집합 (예: "주문", "상품") |
| **Policy** | 보라색 | 특정 이벤트에 반응하여 새로운 커맨드를 생성하는 비즈니스 규칙 |
| **External System** | 핑크색 | 외부 시스템이나 서비스 (예: "결제 게이트웨이") |

#### 5단계 Event Storming 프로세스

**1단계: 주요 비즈니스 이벤트 식별**

| 이벤트 | 설명 |
|---|---|
| 상품이 등록됨 | 판매자가 새로운 상품을 추가 |
| 사용자가 상품을 장바구니에 추가함 | 고객이 상품을 선택 |
| 주문이 생성됨 | 사용자가 결제를 진행하여 주문이 생성됨 |
| 결제가 완료됨 | 사용자가 카드/계좌이체로 결제 성공 |
| 주문이 배송됨 | 주문이 배송 상태로 변경 |
| 주문이 취소됨 | 사용자가 주문 취소 |
| 환불이 완료됨 | 주문 취소 후 환불 처리 |

**2단계: Command와 Aggregate 도출**

| 이벤트 | 발생 조건 (Command) | 관련 Aggregate |
|---|---|---|
| 주문이 생성됨 | 주문을 생성한다(CreateOrder) | Order |
| 결제가 완료됨 | 결제를 승인한다(ApprovePayment) | Payment |
| 주문이 배송됨 | 배송을 시작한다(StartShipping) | Shipping |

**3단계: Actor(사용자 역할) 정의**

| Actor | 설명 |
|---|---|
| 고객(Customer) | 상품을 선택하고 주문을 진행 |
| 판매자(Seller) | 상품을 등록하고 재고를 관리 |
| 결제 시스템(Payment Gateway) | 결제를 처리 |
| 배송 시스템(Delivery Service) | 배송 상태를 관리 |

**4단계: Aggregate 간 관계 설정**

```
[ Customer ]
    └→ [ Cart ]    (상품 추가)
        └→ [ Order ]    (주문 생성)
                ├→ [ Payment ]    (결제 처리)
                ├→ [ Inventory ]  (재고 차감)
                └→ [ Shipping ]   (배송 관리)
```

**5단계: Policy(도메인 규칙) 설정**

| 정책 | 설명 |
|---|---|
| 주문 생성 후 30분 이내 미결제 시 자동 취소 | 일정 시간 내 결제하지 않으면 주문이 무효 |
| 재고가 부족한 경우 주문 불가 | 재고가 0이면 주문 불가 |
| VIP 고객에게 무료 배송 적용 | 특정 고객 등급(VIP)에는 배송비 면제 |

#### 최종 Event Storming 흐름

```
Actor: [ 고객(Customer) ]
└→ Command: [ 장바구니에 상품 추가 ]
   └→ Event: "상품이 장바구니에 추가됨"
      └→ Aggregate: [ Cart ]
         └→ Command: [ 주문 생성 ]
            └→ Event: "주문이 생성됨"
               ├→ Aggregate: [ Order ]
               ├→ Command: [ 결제 승인 ]
               │  └→ Event: "결제가 완료됨"
               │     └→ Aggregate: [ Payment ]
               └→ Command: [ 배송 시작 ]
                  └→ Event: "주문이 배송됨"
                     └→ Aggregate: [ Shipping ]
```

---

## Day 03: MSA 데이터 구현 및 메세징 서비스

### 1. Database-per-Service 패턴과 데이터 독립성

#### Database-per-Service 패턴의 개념

모놀리틱에서는 모든 서비스 로직이 하나의 거대한 중앙 데이터베이스를 공유하지만, **MSA에서는 각 마이크로서비스가 자신만의 전용 데이터베이스를 소유.**

**철저한 캡슐화:** 특정 서비스의 데이터는 오직 그 서비스를 통해서만 접근 가능. 주문 서비스는 상품 서비스 DB에 직접 SQL 쿼리를 던질 수 없으며, 반드시 상품 서비스의 API를 통해서만 데이터를 조회.

#### 장점

1. **완전한 데이터 독립성 및 배포 자율성 보장:** DB 스키마 변경이 다른 서비스에 영향 없음
2. **폴리글랏 데이터베이스(Polyglot Persistence) 지원:** 비즈니스 특성에 맞는 최적의 DB 엔진을 서비스별로 다르게 선택
   - 주문/결제 서비스 → **관계형 DB (MySQL, PostgreSQL)**
   - 상품 추천/카탈로그 서비스 → **NoSQL DB (MongoDB)**
3. **완벽한 장애 격리 (Fault Isolation):** 결제 DB에 장애가 발생하더라도, 상품 조회 DB는 영향을 받지 않음

#### 단점 및 트레이드오프

1. **데이터 중복 및 동기화 비용 발생:** 공통으로 필요한 데이터가 각 서비스 DB에 중복 저장
2. **분산 환경의 데이터 일관성(Data Consistency) 유지의 어려움:** JOIN이나 외래키 제약조건을 사용할 수 없음. Saga 패턴이나 이벤트 기반 동기화 기법을 직접 구현해야 함
3. **운영 및 인프라 복잡도 가중:** 각 DB별로 백업, 모니터링, 커넥션 풀 관리, 가용성 확보(HA 구성)를 개별적으로 수행

---

### 2. 서비스 특성에 맞는 RDBMS 선택 전략

#### MySQL: 데이터 정합성과 트랜잭션의 표준

**적합한 서비스 유형:** 주문 서비스, 결제 서비스, 회원(Auth) 서비스

**주요 장점:**
- 철저한 ACID 트랜잭션 보장
- 강력한 데이터 정합성 (외래키 제약조건, 고유 키)
- 풍부한 생태계

```sql
-- 트랜잭션이 필요한 주문 처리
BEGIN TRANSACTION;
-- 1. 주문 테이블에 PENDING 상태로 주문 생성
INSERT INTO orders (customer_id, total_amount, status)
VALUES (1, 100000, 'PENDING');
-- 2. 재고 테이블에서 재고를 1개 차감
UPDATE inventory SET stock = stock - 1 WHERE product_id = 123;
-- 모든 작업이 완벽할 때 영구 반영
COMMIT;
```

#### PostgreSQL: 유연성과 고급 기능을 겸비한 객체-관계형 DB

**적합한 서비스 유형:** 상품 카탈로그 서비스, 리뷰 서비스, 위치 기반 서비스(배송 추적 등)

**주요 장점:**
- 강력한 JSON/JSONB 지원: NoSQL처럼 복잡한 비정형 문서 데이터를 저장하고 인덱싱 가능
- 지리 정보 처리(PostGIS): 실시간 배송 추적에 최적
- 뛰어난 동시성 제어(MVCC): 대량의 읽기/쓰기 복잡한 쿼리에서 락(Lock) 경합이 적어 성능이 우수

```sql
-- PostgreSQL에서 JSONB 컬럼을 활용해 구조화된 상품 스펙 삽입
INSERT INTO products (name, price, specs, variants)
VALUES ('Smartphone', 999.99,
  '{ "color": "black", "storage": "128 GB", "features": ["5G", "Dual Camera"] }'::jsonb,
  '[ {"color": "red", "stock": 10}, {"color": "blue", "stock": 5} ]'::jsonb
);
```

| 비교 항목 | MySQL | PostgreSQL |
|---|---|---|
| 주요 철학 | 빠르고 직관적, 표준적인 RDBMS 기능에 충실 | 표준 SQL을 엄격히 준수하며 확장 기능이 풍부 |
| 비정형 데이터 처리 | JSON 지원이 추가되었으나 다소 제한적 | JSONB 타입을 통한 강력한 인덱싱 및 NoSQL급 처리 |
| 복잡한 쿼리 성능 | 단순 조회 및 트랜잭션 위주 환경에서 매우 빠름 | 복잡한 Join, 대량 서브쿼리, 분석형 쿼리에 강함 |
| 추천 배포 단위 | 주문/결제 마이크로서비스 | 상품 전시/리뷰/배송 마이크로서비스 |

---

### 3. NoSQL 및 인메모리 DB 활용 전략

#### MongoDB: 자유로운 스키마와 대용량 문서(Document) 처리

**적합한 서비스 유형:** 상품 카탈로그 서비스, 전시 서비스, 실시간 이벤트 데이터 수집, 비정형 로그 저장

**주요 장점:**
- **스키마 유연성:** JSON 형태의 문서(Document) 단위로 데이터를 저장하므로 구조 변화에 유연
- **강력한 수평적 확장:** 샤딩(Sharding) 아키텍처가 네이티브하게 지원
- **높은 가용성과 빠른 쿼리:** 복제셋(Replica Set) 구성, 연관 데이터를 하나의 문서에 Embed 구조로 저장

```json
{
    "_id": "507f1f77bcf86cd799439011",
    "name": "iPhone 13",
    "price": 999.99,
    "category": "Electronics",
    "specs": {
        "color": "Space Gray",
        "storage": "128GB",
        "features": ["5G", "Face ID", "Dual Camera"]
    },
    "reviews": [
        { "user": "user123", "rating": 5, "comment": "Great phone!" }
    ],
    "stock": 100
}
```

#### Redis: 글로벌 분산 시스템의 방파제, 인메모리 데이터 스토어

**적합한 서비스 유형:** 세션 관리 서비스, 캐시(Cache) 서비스, 실시간 선착순 이벤트(쿠폰/순위표)

**주요 장점:**
- **초고속 읽기/쓰기:** 모든 데이터 연산이 메모리(RAM) 상에서 이루어짐 (초당 수십만 건, 밀리초 단위)
- **다양한 인메모리 자료구조:** Strings, Hashes, Lists, Sets, Sorted Sets 등 지원
- **만료 시간(TTL) 자동화:** 데이터마다 유효 기간 설정 가능 (일회성 인증 토큰이나 세션 관리에 최적)
- **분산 캐시 기능:** 여러 마이크로서비스가 공통으로 바라보는 중앙 집중식 분산 캐시 레이어

#### MongoDB vs Redis 조합 활용

**Look-Aside 캐시 패턴:**
사용자가 상품 상세 페이지를 요청하면, **메인 저장소인 MongoDB로 가기 전 먼저 Redis를 확인.** 캐싱된 상품 정보가 있으면 즉시 반환, 없을 경우에만 MongoDB에서 데이터를 긁어와서 Redis에 다시 채워 넣는 방식.

```
[ 유저 요청 ] → [ API Gateway ] → [ 마이크로서비스 ]
                                        │
                 ┌──────────────┐  ┌──────────────┐
                 │ Redis 스토어   │  │ MongoDB 스토어 │
                 │ (In-Memory)  │  │ (Document)   │
                 │ - 유저 인증 세션│  │ - 복잡한 상품 상세│
                 │ - 베스트셀러   │  │ - 리뷰 데이터  │
                 │ - 초고속 캐싱  │  │ - 마케팅 로그  │
                 └──────────────┘  └──────────────┘
```

---

### 4. 실시간 분석을 위한 전문 검색 엔진, Elasticsearch

**적합한 서비스 유형:** 통합 검색 서비스, 카테고리 필터 검색, 로그 수집 및 분석 시스템(ELK 스택), 실시간 인프라 모니터링

**아키텍처적 특성:**
- **역색인(Inverted Index)** 구조를 사용하여 수천만 건의 문서 중 키워드가 포함된 문서를 즉시 검색
- 실시간에 가까운(Near Real-Time) 분석 (보통 1초 이내)
- 네이티브 분산 처리 지원 (클러스터, 샤드)
- RESTful API 기반 인터페이스 (JSON)

**MSA에서의 데이터 싱크(Sync) 전략:**
1. **Message Broker (Kafka) 활용:** 상품 서비스가 Kafka로 이벤트를 발행 → 검색 서비스가 이벤트를 소비(Consume)하여 Elasticsearch에 데이터를 동기화 (시스템 간 결합도가 가장 낮음)
2. **CDC (Change Data Capture) / Logstash 활용:** 상품 DB의 바이너리 로그를 실시간 감시하다가, 데이터 변화가 감지되면 Logstash나 Debezium을 통해 Elasticsearch로 자동 밀어 넣기

---

### 5. 분산 시스템의 데이터 동기화와 최종적 일관성 실무

#### 최종적 일관성 (Eventual Consistency)

- **강한 일관성:** 사용자가 데이터를 수정하면, 전 세계 그 어떤 사용자가 조회하더라도 무조건 수정이 완료된 최신 데이터만 보여야 함 (RDBMS 트랜잭션의 특징)
- **최종적 일관성:** 데이터가 변경되었을 때 모든 분산 노드에 즉각 반영되지는 않지만, 시간이 흐른 뒤 결국 모든 데이터가 동기화되어 일치하게 되는 방식

**주요 유지 전략 3가지:**

| 전략 | 설명 | 예제 |
|---|---|---|
| Event-Driven Architecture | Kafka, RabbitMQ 등을 활용하여 이벤트 기반 데이터 동기화 | 주문 생성 시, 결제 시스템에 이벤트 전송 |
| SAGA 패턴 | 서비스 간 상태 변경을 트랜잭션 단위로 수행하고, 실패 시 보상 트랜잭션 실행 | 결제 실패 시 주문을 자동 취소 |
| Retry & Compensation | 장애 발생 시 지수 백오프(Exponential Backoff) 전략으로 재시도, 복구 불가능하면 보상 처리 | 재고 업데이트 실패 시 일정 시간 후 재시도 |

#### 이벤트 기반 동기화 시 발생할 수 있는 치명적인 함정

**함정 시나리오: 이벤트 순서 뒤바뀜 (Race Condition)**

1. `01:00:00` 유저가 주문함 → `OrderCreated` (주문완료) 이벤트 발행
2. `01:10:00` 유저가 바로 취소함 → `OrderCancelled` (주문취소) 이벤트 발행
3. 네트워크 문제 발생: 주문완료 이벤트가 지연됨
4. 결제 서비스에 주문취소 이벤트가 먼저 도착 → 결제 DB 상태를 [주문취소]로 변경
5. 뒤늦게 도착한 주문완료 이벤트가 결제 DB 상태를 [주문완료]로 덮어써 버림

> **결과: 사용자는 주문을 분명히 취소했는데, 시스템 데이터는 [주문완료] 상태로 영구적으로 남아 버리는 데이터 오염(정합성 파괴)이 발생!**

**해결책 A: 타임스탬프(또는 버전) 비교 및 덮어쓰기 방지 (낙관적 락 패턴)**
- 이벤트 페이로드에 포함된 생성 시간(`createdAt`) 또는 순차적 버전 번호를 DB 컨텍스트 내에서 비교
- 이벤트의 시간이 현재 DB에 기록된 시점보다 과거라면 무시(Drop)

**해결책 B: 실시간 상태 조회 및 상태 전이 검증 (State Validation)**
- 이벤트를 받았을 때 원본 소스(주문 서비스)의 현재 상태를 실시간으로 교차 검증
- 실제 마스터 데이터가 이미 [주문취소] 상태임을 확인하게 되므로, 나중에 도착한 주문완료 이벤트의 상태 변경 요청을 거절

---

### 6. 메시징 시스템

서비스 간에 "우체통(Broker)"을 두어, 서로 직접 호출하지 않고 메시지를 던져두면 알아서 가져가게 만드는 구조.

- **프로듀서 (Producer):** 메시지(이벤트)를 생성하여 브로커에게 보냄
- **브로커 (Broker):** 메시지를 안전하게 수령하여 임시 또는 영구 저장하고, 적절한 컨슈머에게 전달
- **컨슈머 (Consumer):** 브로커에 쌓인 메시지를 가져와서 자신의 비즈니스 로직을 처리

#### Apache Kafka

메시지 브로커라기보다 **"분산 커밋 로그(Distributed Commit Log)"**에 가까움. 메시지를 파일 시스템(디스크)에 순서대로 이어 붙이는 방식으로 저장하며, **컨슈머가 메시지를 읽어가도 메시지가 즉시 사라지지 않고 남아있는 것**이 가장 큰 특징.

**핵심 개념:**
- **브로커(Broker):** 카프카 서버 인스턴스. 보통 최소 3대 이상의 클러스터(Cluster)로 운영
- **토픽(Topic):** 데이터가 들어오는 우편함(카테고리). 예: `order-events`, `payment-events`
- **파티션(Partition):** 토픽을 여러 개로 쪼갠 파일 분할 단위. Append-only. 각 메시지는 고유한 오프셋(Offset)을 부여
- **프로듀서(Producer):** 메시지를 특정 토픽으로 발행. 키(Key) 지정 시 특정 파티션으로만 데이터 전송 가능
- **컨슈머 그룹(Consumer Group):** 파티션과 컨슈머를 1:1 구조로 매핑하여 병렬로 초고속 분산 처리. 리밸런싱(Rebalancing) 기능

**카프카가 고성능과 대용량 처리를 달성하는 방법:**
1. **페이지 캐시(Page Cache)와 디스크 순차 I/O:** 순차 I/O(Sequential I/O)는 메모리 접근만큼 빠름
2. **제로 카피(Zero-Copy) 기술:** JVM 가상 머신을 거치지 않고 디스크 파일 데이터를 커널 공간에서 곧바로 네트워크 소켓으로 전송
3. **분산 복제(Replication) 인프라:** 리더(Leader) 파티션이 다운되더라도 팔로워(Follower) 파티션이 즉시 리더로 선출

#### RabbitMQ

정통적인 **AMQP 프로토콜**을 충실히 따르는 전통적인 메시지 브로커. 메시지를 생산자가 던지면 큐에 배달해 주고, **소비자가 읽어가면 큐에서 메시지를 즉시 삭제.**

**핵심 개념:**
- **익스체인지(Exchange):** 프로듀서로부터 받은 메시지를 어떤 큐로 보낼지 결정하는 우체부(라우터)
- **바인딩(Binding) & 큐(Queue):** Exchange와 메시지가 최종 저장되는 Queue를 연결하는 배달 규칙

**라우팅 규칙:**
- Direct: 정확히 일치하는 라우팅 키로 배달
- Fanout: 연결된 모든 큐에 메시지 전체 브로드캐스팅
- Topic: 패턴 매칭(예: `order.*`, `payment.#`)을 통한 스마트 배달

#### Kafka vs RabbitMQ 핵심 비교

| 비교 항목 | Apache Kafka (카프카) | RabbitMQ (래빗MQ) |
|---|---|---|
| 핵심 아키텍처 | 분산 커밋 로그 (Append-only Log) | 전통적인 메시지 큐 (Smart Broker) |
| 메시지 저장 방식 | 디스크에 영구/장기 저장 (보관 주기 설정) | 메모리 중심, 소비 완료 시 큐에서 즉시 삭제 |
| 메시지 라우팅 | 토픽 기반 단순 라우팅만 가능 | Exchange를 통한 고도화되고 유연한 라우팅 |
| 메시지 순서 보장 | 파티션 내부에서는 완벽한 순서 보장 | 큐 내부에서 보장되나 병렬 처리 시 뒤틀릴 수 있음 |
| 데이터 재생 (Replay) | 가능 (Offset을 되돌려 과거 이벤트 다시 처리) | 불가능 (소비되면 소멸함) |
| 적합한 유즈케이스 | 대용량 로그 수집, 이벤트 스트리밍, 복잡한 MSA 이벤트 기반 동기화 (Saga 패턴) | 라우팅 규칙이 복잡한 메시징, 실시간 알림 발송, 백그라운드 작업 비동기 처리 |

---

### 7. 분산 트랜잭션의 해법: Saga 패턴과 Event Sourcing

#### Saga 패턴: 연속된 로컬 트랜잭션과 보상 메커니즘

전체 비즈니스 프로세스를 여러 개의 독립적인 '로컬 트랜잭션' 시퀀스로 쪼개어 처리하는 방식.

**보상 트랜잭션의 핵심 원칙:** 하드웨어적인 `ROLLBACK`을 내릴 수 없으므로, **앞선 단계의 데이터를 원상복구(상쇄) 시키는 비즈니스 로직을 역순으로 직접 실행.**

**실전 이커머스 적용 시나리오:**
1. **T1 (주문 서비스):** 주문서 생성 및 상태를 `PENDING`으로 저장 (성공)
2. **T2 (결제 서비스):** 사용자의 카드 대금 결제 승인 완료 (성공)
3. **T3 (재고 서비스):** 상품 재고를 확인했으나 [재고 부족]으로 실패! (장애 발생)
4. **C2 (결제 취소 보상 트랜잭션):** 결제 서비스에게 승인 취소(환불) API 호출 또는 이벤트 전파
5. **C1 (주문 취소 보상 트랜잭션):** 주문 서비스의 주문 상태를 `CANCELLED`로 변경

#### Event Sourcing: 최종 상태가 아닌 '과거의 기록'을 저장하는 방식

전통적인 시스템은 데이터의 '현재 상태(Current State)'만 저장. 반면 Event Sourcing은 **그 상태에 이르게 된 모든 변경 이력(Event)을 로그 형태로 순서대로 디스크에 적재.**

**은행 계좌 도메인으로 비교:**
- **기존 방식(State-centric):** `Account` 테이블의 `balance` 컬럼 하나만 두고 계속 `UPDATE` 쿼리로 덮어쓰기. DB 상태: `balance: 60원`
- **Event Sourcing 방식:** 발생한 사실(Fact)을 이벤트 저장소(Event Store)에 순차적으로 Append

```
seq  aggregate_id  event_type           payload              occurred_at
1    ACC-001       AccountOpened        { "balance": 0 }     09:00:01
2    ACC-001       MoneyDeposited       { "amount": 100 }    09:01:14
3    ACC-001       MoneyWithdrawn       { "amount": 20 }     09:15:42
4    ACC-001       MoneyDeposited       { "amount": 10 }     10:02:07
5    ACC-001       MoneyWithdrawn       { "amount": 30 }     11:30:55
```

**현재 상태의 계산 (State Replay):** 저장된 이벤트를 처음부터 꺼내와 `0 + 100 - 20 + 10 - 30` 이라는 더하기/빼기 연산을 실시간으로 재생(Replay)하여 최종 결과인 `60원`을 계산

**장점:**
- **완벽한 감사 추적(Audit Trail):** 데이터가 왜 이렇게 변했는지 100% 추적이 가능
- **동시성 충돌 없음:** 오직 `INSERT(Append)` 작업만 일어나므로 행 잠금(Row Lock)이나 수정(Update) 경합이 없어 쓰기 속도가 극도로 빠름

**단점 및 실무 해결책 (Snapshot):**
- 재생 성능의 한계: 이벤트가 수백만 건이면 처음부터 연산해야 함
- **실무 해결책:** 매 1,000번째 이벤트마다 그때까지의 중간 계산 결과 상태를 스냅샷(Snapshot)으로 저장. 최신 스냅샷을 가져온 뒤, 그 이후의 최신 이벤트 몇 개만 더해서 최종 상태를 빠르게 계산

---

### 8. Spring Boot와 Apache Kafka 연동 실습

#### 1) 카프카 인프라 세부 설정

```java
@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${spring.kafka.consumer.group-id}")
    private String groupId;

    // Kafka Admin 설정
    @Bean
    public KafkaAdmin kafkaAdmin() {
        Map<String, Object> configs = new HashMap<>();
        configs.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        return new KafkaAdmin(configs);
    }

    // 토픽 자동 생성 설정
    @Bean
    public NewTopic orderTopic() {
        return TopicBuilder.name("order-event")   // 토픽 이름
                .partitions(3)
                .replicas(1)
                .configs(Map.of(
                    "cleanup.policy", "delete",
                    "retention.ms", "604800000" // 7 days
                ))
                .build();
    }

    // Kafka Producer 설정
    @Bean
    public ProducerFactory<String, String> producerFactory() {
        Map<String, Object> configProps = new HashMap<>();
        configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        return new DefaultKafkaProducerFactory<>(configProps);
    }

    // KafkaTemplate 설정
    @Bean
    public KafkaTemplate<String, String> kafkaTemplate() {
        return new KafkaTemplate<>(producerFactory());
    }

    // Kafka Consumer 설정
    @Bean
    public ConsumerFactory<String, String> consumerFactory() {
        Map<String, Object> configProps = new HashMap<>();
        configProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        configProps.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        configProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        configProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        configProps.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        return new DefaultKafkaConsumerFactory<>(configProps);
    }

    // Kafka Listener Container Factory — MANUAL_IMMEDIATE Ack 모드
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, String> factory =
            new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory());
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        return factory;
    }
}
```

#### 2) 이벤트 모델 정의

```java
@Data
public class OrderEvent {
    public enum EventType {
        ORDER_CREATED,
        ORDER_COMPLETED,
        ORDER_CANCELLED
    }

    private String eventId;
    private EventType eventType;
    private Long orderId;
    private Long userId;
    private Long productId;
    private Integer quantity;
    private String status;
}
```

#### 3) 메시지 발행자 구현 (OrderEventPublisher)

```java
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topicName = "order-event";

    public void publishOrderCreated(Order order) {
        OrderEvent event = new OrderEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setEventType(OrderEvent.EventType.ORDER_CREATED);
        event.setOrderId(order.getId());
        event.setUserId(order.getUserId());
        event.setProductId(order.getProductId());
        event.setQuantity(order.getQuantity());
        event.setStatus(order.getStatus());
        publish(event);
    }

    private void publish(OrderEvent event) {
        log.info("Kafka 메시지 전송 시도: eventType={}, orderId={}",
            event.getEventType(), event.getOrderId());
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topicName, event.getOrderId().toString(), payload)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Kafka 메시지 전송 실패: topic={}, eventType={}, orderId={}",
                            topicName, event.getEventType(), event.getOrderId(), ex);
                        return;
                    }
                    log.info("Kafka 메시지 전송 성공: topic={}, partition={}, offset={}",
                        topicName,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
                });
        } catch (Exception e) {
            log.error("Kafka 메시지 직렬화 실패", e);
        }
    }
}
```

---

## Day 04: MSA 운영 및 모니터링 구축 실습

### 1. 분산 추적(Distributed Tracing)의 이해와 Zipkin/Sleuth 실전 구축

MSA에서는 사용자 요청이 여러 서비스로 찢어지기 때문에 다음과 같은 페인 포인트가 발생:
- **원인 불명의 지연:** "주문 버튼을 눌렀는데 5초 동안 멈춰 있어요. 주문/결제/재고 중 누구?"
- **장애 추적의 한계:** 서비스 C에서 에러가 났는데, 이 요청이 서비스 A에서 시작된 건지 연관 관계를 찾기 어려움

> **해결 방법: Trace ID와 Span ID**
> 분산 추적은 최초 요청이 들어올 때 시스템 전체를 관통하는 고유한 **Trace ID**를 발급하고, HTTP 헤더나 카프카 메시지 페이로드에 이 ID를 심어 다음 서비스로 전파(Propagation)

#### Trace와 Span

- **Trace (트레이스):** 사용자의 최초 요청부터 마지막 응답까지 전체 실행 경로를 나타내는 큰 테두리. 하나의 Trace는 여러 개의 Span으로 구성
- **Span (스팬):** 마이크로서비스 내부의 단일 작업 단위 (예: 하나의 HTTP API 호출, 하나의 DB 쿼리 실행). 작업의 시작/종료 시간 및 상태 코드가 기록

#### Zipkin 연동

**Docker Compose로 Zipkin 서버 구동:**
```yaml
zipkin:
  image: openzipkin/zipkin:latest
  ports:
    - "9411:9411"
  networks:
    - order-network
```

**Spring Boot 의존성 추가 (build.gradle):**
```groovy
dependencies {
    implementation 'io.micrometer:micrometer-tracing-bridge-brave'
    implementation 'io.zipkin.reporter2:zipkin-reporter-brave'
}
```

**아키텍처 환경 설정 (application.yml):**
```yaml
management:
  tracing:
    sampling:
      probability: 1.0      # 100% 수집
    propagation:
      type: b3,w3c           # Zipkin 방식(b3) + 글로벌 웹 표준 방식(w3c)
  observations:
    annotations:
      enabled: true          # @Observed 애노테이션 기반 모니터링 자동화
zipkin:
  tracing:
    endpoint: http://zipkin:9411/api/v2/spans
```

| 설정 | 설명 |
|---|---|
| `tracing.sampling.probability: 1.0` | 발생한 모든 요청(100%)을 추적하여 Zipkin으로 보냄 |
| `tracing.propagation.type: b3,w3c` | 전통적인 Zipkin 방식(b3)과 글로벌 웹 표준 방식(w3c)을 동시에 지원 |
| `observations.annotations.enabled: true` | `@Observed` 기반의 모니터링 자동화 기능 |
| `zipkin.tracing.endpoint` | 추적 데이터를 최종 저장할 중앙 Zipkin 서버의 데이터 수집 주소 |

#### 마이크로서비스 간 호출 트레이싱 테스트

**테스트 요청:**
```
POST http://localhost:8083/api/order/1
```

**Span 타임라인 분석:**
```
[ 전체 트레이스 기간 (Total Duration): 228.415ms / 총 Span 수: 6개 ]

■ Span 1: order-api: http post /api/order [102.140ms]
  |===================================| (사용자가 체감한 HTTP 응답 시간)

  ■ Span 2: order-api: create order [39.113ms]
    |=============| (RDBMS에 주문 데이터 삽입)

  ■ Span 3: order-api: publish order event [32.224ms]
    |==========| (카프카 이벤트를 만들기 위해 가공하는 시간)

  ■ Span 4: order-api: order-event send [152.099ms]
    |================================================| (카프카 브로커로 전송)

                    ■ Span 5: order-api: order-event receive [3.875ms]
                                                             |= (카프카 브로커가 수신한 시점)

                    ■ Span 6: order-api: consume order event
                                                             |==> (백그라운드에서 이벤트 컨슘 시작)
```

**핵심 인사이트:**
- Span 4(order-event send)가 152ms로 HTTP 응답 시간인 102ms보다 김 → **비동기 논블로킹(Non-blocking)**이 완벽하게 작동하고 있음을 증명. 웹 스레드는 카프카 저장을 완료하든 말든 102ms 시점에 유저에게 응답을 주고 끝남

---

### 2. Prometheus & Grafana 메트릭 수집

#### 모니터링 인프라 아키텍처

```
Spring Boot Actuator + Micrometer
  → /actuator/prometheus 엔드포인트로 메트릭 노출
      ↓ (Pull 방식)
Prometheus (프로메테우스)
  → 주기적으로 각 마이크로서비스의 엔드포인트를 찔러 메트릭을 당겨오는 시계열 데이터베이스
      ↓
Grafana (그라파나)
  → Prometheus에 저장된 원시 메트릭 데이터를 이쁜 그래프와 대시보드로 시각화
```

#### docker-compose 환경에서 인프라 구동하기

**Prometheus 셋업:**
```yaml
prometheus:
  image: prom/prometheus:latest
  ports:
    - "9090:9090"
  volumes:
    - ./prometheus/prometheus.yml:/etc/prometheus/prometheus.yml
    - prometheus_data:/prometheus
  command:
    - '--config.file=/etc/prometheus/prometheus.yml'
    - '--storage.tsdb.path=/prometheus'
    - '--web.console.libraries=/usr/share/prometheus/console_libraries'
    - '--web.console.templates=/usr/share/prometheus/consoles'
  networks:
    - order-network
  restart: always
```

**Grafana 셋업:**
```yaml
grafana:
  image: grafana/grafana:latest
  ports:
    - "3000:3000"
  environment:
    - GF_SECURITY_ADMIN_USER=admin
    - GF_SECURITY_ADMIN_PASSWORD=admin
    - GF_USERS_ALLOW_SIGN_UP=false
  volumes:
    - grafana_data:/var/lib/grafana
    - ./grafana/provisioning/datasources:/etc/grafana/provisioning/datasources
    - ./grafana/provisioning/dashboards:/etc/grafana/provisioning/dashboards
    - ./grafana/dashboards:/var/lib/grafana/dashboards
  depends_on:
    - prometheus
  networks:
    - order-network
  restart: always
```

#### 프로메테우스 수집 설정 (prometheus.yml)

```yaml
global:
  scrape_interval: 15s        # 기본 메트릭 수집 주기
  evaluation_interval: 15s    # 경고 규칙 평가 주기

scrape_configs:
  - job_name: 'prometheus'    # 프로메테우스 자기 자신 모니터링
    static_configs:
      - targets: ['localhost:9090']

  - job_name: 'spring-boot'   # 스프링 부트 애플리케이션 모니터링
    metrics_path: '/actuator/prometheus'
    scrape_interval: 5s       # 5초마다 빠르게 데이터를 긁어옴
    static_configs:
      - targets: ['order-api:8083']
```

---

### 3. Spring Boot 애플리케이션 Metrics 활성화 및 수집 검증

#### 의존성(Dependency) 및 환경 설정

**build.gradle:**
```groovy
dependencies {
    // 애플리케이션의 상태, 메트릭, 덤프 등 모니터링 엔드포인트를 제공
    implementation 'org.springframework.boot:spring-boot-starter-actuator'
    // Actuator가 수집한 지표를 프로메테우스가 읽을 수 있는 시계열 텍스트 포맷으로 변환
    implementation 'io.micrometer:micrometer-registry-prometheus'
}
```

**application.yml:**
```yaml
management:
  endpoints:
    web:
      exposure:
        include: prometheus,health,info,metric
  endpoint:
    health:
      show-details: always    # 헬스체크 시 상세한 컴포넌트 상태 항상 표시
    metrics:
      enabled: true
  prometheus:
    enabled: true
  metrics:
    export:
      prometheus:
        enabled: true
    tags:
      # 프로메테우스에 저장되는 모든 메트릭에 [application="서비스명"] 태그를 강제로 주입
      application: ${spring.application.name:order-api}

# 구버전 또는 컴포넌트 호환성을 위한 백업 설정 명시
management.prometheus.metrics.export.enabled: true
```

#### Actuator Endpoint 데이터 수집 검증

```
http://localhost:8083/actuator/prometheus
```

수집된 원시 메트릭 데이터 예시:

```
# HELP jvm_gc_memory_allocated_bytes_total Incremented for an increase in the size of the (young) heap memory pool
# TYPE jvm_gc_memory_allocated_bytes_total counter
jvm_gc_memory_allocated_bytes_total{application="order-api",} 3.0408704E8

# HELP hikaricp_connections_active Active connections
# TYPE hikaricp_connections_active gauge
hikaricp_connections_active{application="order-api",pool="HikariPool-1",} 0.0

# HELP executor_pool_core_threads The core number of threads for the pool
# TYPE executor_pool_core_threads gauge
executor_pool_core_threads{application="order-api",name="applicationTaskExecutor",} 8.0

# HELP jvm_threads_states_threads The current number of threads having NEW state
# TYPE jvm_threads_states_threads gauge
jvm_threads_states_threads{application="order-api",state="timed-waiting",} 6.0
jvm_threads_states_threads{application="order-api",state="waiting",} 13.0
jvm_threads_states_threads{application="order-api",state="runnable",} 6.0
```

---

### 4. Grafana 대시보드 구축을 통한 핵심 메트릭 시각화

#### Grafana에 Prometheus 데이터 소스(Data Source) 등록

1. 브라우저에서 `http://localhost:3000` 접속
2. 최초 로그인: `admin` / `admin`
3. Configuration (톱니바퀴) > Data Sources > Add data source > **Prometheus** 선택
4. URL: `http://localhost:9090`
5. Save & test → "Data source is working" 확인

#### 커스텀 모니터링 패널 생성 및 PromQL 매핑

**패널 A: JVM 힙 메모리 실시간 사용량 측정 (Memory Leak 방어)**
- 비즈니스 목적: 힙 메모리 고갈 현상과 가비지 컬렉션(GC) 이후의 메모리 트렌드를 추적하여 OOM을 선제 대응
- PromQL: `jvm_memory_used_bytes{area="heap"}`
- `{area="heap"}` 라벨 필터로 힙 영역 메모리 소모 바이트량만 핀포인트로 필터링하여 선형 그래프로 시각화

```json
{
  "id": 101,
  "title": "JVM 힙 메모리 실시간 사용량 (Memory Leak 방어)",
  "type": "timeseries",
  "datasource": { "type": "prometheus", "uid": "default" },
  "targets": [{
    "expr": "jvm_memory_used_bytes{area=\"heap\"}",
    "legendFormat": "{{application}} - Heap Memory"
  }],
  "fieldConfig": {
    "defaults": {
      "custom": { "drawStyle": "line", "lineInterpolation": "smooth", "fillOpacity": 10 },
      "unit": "bytes"
    }
  }
}
```

**패널 B: 서비스별 전체 HTTP 요청 수 추적 (Traffic Volume 측정)**
- 비즈니스 목적: 각 마이크로서비스별 요청 수(RPS)를 모니터링하여 갑작스러운 대규모 트래픽 유입이나 DDoS 공격 징후를 감지
- PromQL: `http_server_requests_seconds_count`
- 앞서 스프링 설정에서 심어둔 태그 덕분에 하나의 차트 안에서 `application="order-api"` 등 각 마이크로서비스별 요청 카운트가 멀티 라인 그래프로 분리

```json
{
  "id": 102,
  "title": "서비스별 전체 HTTP 요청 수 (Traffic Volume 측정)",
  "type": "timeseries",
  "datasource": { "type": "prometheus", "uid": "default" },
  "targets": [{
    "expr": "http_server_requests_seconds_count",
    "legendFormat": "{{application}} ({{method}} {{uri}})"
  }],
  "fieldConfig": {
    "defaults": {
      "custom": { "drawStyle": "line", "lineInterpolation": "linear", "fillOpacity": 0 },
      "unit": "short"
    }
  }
}
```