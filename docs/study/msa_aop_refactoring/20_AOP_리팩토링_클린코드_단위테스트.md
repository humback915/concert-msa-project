# 20. AOP, 리팩토링, 클린코드, 단위테스트

---

## 목차

- [1일차. Spring AOP 활용하기](#1일차-spring-aop-활용하기)
- [2일차. 리팩토링과 클린코드](#2일차-리팩토링과-클린코드)
- [3일차. 단위 테스트 작성 연습](#3일차-단위-테스트-작성-연습)
- [4일차. 하네스 엔지니어링](#4일차-하네스-엔지니어링)

---

# 1일차. Spring AOP 활용하기

## 1. Spring AOP: 흩어진 관심사를 하나로 모으는 기술

### AOP의 개념과 필요성

**AOP(관점 지향 프로그래밍)** 는 복잡하게 얽혀있는 코드 속에서 공통된 기능을 깔끔하게 분리하여 코드의 가독성과 유지보수성을 높이는 기술이다.

**문제 상황: 흩어지고 얽혀있는 코드**

- 로깅, 트랜잭션 관리, 보안 검증 등 부가 기능들이 여러 비즈니스 로직에서 반복적으로 나타남
- 이를 **횡단 관심사(Cross-Cutting Concern)** 라고 부름

AOP가 없으면 다음과 같은 문제가 발생한다:
1. **코드 흩어짐 (Code Scattering):** 로깅 코드가 여러 곳에 흩어져 있음
2. **코드 얽힘 (Code Tangling):** 핵심 비즈니스 로직과 부가 기능 로직이 한 메서드 안에 뒤섞임

### 해결책: AOP를 통한 관심사의 분리

- 횡단 관심사를 별도의 모듈(Aspect)로 빼내고, 핵심 비즈니스 로직은 순수하게 유지
- **핵심 로직 분리:** 비즈니스 로직은 오직 자신의 역할에만 집중
- **유지보수성 향상:** Aspect 모듈 하나만 수정하면 모든 관련 지점에 일괄 적용
- **재사용성 증가:** Aspect 모듈을 다른 비즈니스 로직에도 손쉽게 재사용

---

## 2. AOP 주요 개념 이해하기

### Aspect (관점): "누가" - 무대 감독

- 횡단 관심사를 모듈화한 클래스 (로깅, 시간 측정 등 부가 기능들을 한데 모아놓은 모듈)
- `@Aspect`와 `@Component` 어노테이션을 함께 붙여 Spring Bean으로 등록

```java
@Aspect
@Component
public class LoggingAspect {
    // Advice와 Pointcut이 정의됨
}
```

### Advice (조언): "무엇을, 언제" - 지시 사항

Aspect가 수행하는 **실제 동작(부가 기능)** 과 그 동작을 수행할 **시점** 을 정의한 메서드.

| Advice | 설명 |
|---|---|
| `@Before` | 핵심 로직 실행 **전** |
| `@After` | 핵심 로직 실행 **후** (성공/실패 무관) |
| `@AfterReturning` | 핵심 로직이 **정상 실행된 후** |
| `@AfterThrowing` | 핵심 로직에서 **예외 발생 후** |
| `@Around` | 핵심 로직 실행 **전과 후 모두** (가장 강력) |

### JoinPoint (결합 지점): "어디에 적용 가능한가" - 모든 연기 시점

- Advice가 적용될 수 있는 **모든 지점** (Spring AOP에서는 '메서드 실행' 시점이 유일한 JoinPoint)
- `JoinPoint` 객체를 통해 현재 실행 중인 메서드의 이름, 파라미터 등 정보를 얻을 수 있음

### Pointcut: "정확히 어디에" 적용할지 선별하기

수많은 JoinPoint 중에서 Advice를 **정확히 어디에 적용할지 선별** 하는 표현식(필터링 규칙).

#### 1) `execution()` - 가장 강력하고 정밀한 지시자

- 메서드의 시그니처(리턴 타입, 이름, 파라미터 등)를 기준으로 매우 정밀하게 적용 대상 선택
- **문법:** `execution([수식어] 리턴타입 [클래스경로.]메서드명(파라미터))`
- **장점:** 기존 코드를 전혀 수정하지 않고 AOP 적용 가능
- **단점:** 문자열 기반이라 리팩토링 시 AOP가 적용되지 않는 문제 발생 가능

#### 2) `within()` - 특정 타입(클래스/패키지) 범위 지정

- 메서드 시그니처에 신경 쓰지 않고, 오직 **타입(클래스 또는 패키지)** 을 기준으로 범위 지정
- `execution`보다 표현식이 간결하고 명확

#### 3) `@annotation()` - 특정 어노테이션 기준

- 개발자가 직접 만든 커스텀 어노테이션이 붙은 메서드에만 AOP를 적용
- **장점:** 명시성과 리팩토링 안전성이 높음
- **단점:** 핵심 로직 코드에 직접 어노테이션을 추가해야 함

#### 언제 무엇을 쓸까?

| 표현식 | 적용 대상 | 주요 사례 |
|---|---|---|
| `execution()` | 특정 메서드 실행 시점 | 세밀한 제어가 필요할 때 |
| `within()` | 특정 클래스/패키지 내부의 모든 메서드 | 포괄적인 동작을 정의할 때 |
| `@annotation()` | 특정 어노테이션이 붙은 메서드 | 선택적으로 적용할 때 |

### Pointcut 재사용: `@Pointcut` 어노테이션

동일한 Pointcut 표현식을 여러 Advice에서 사용해야 할 경우, `@Pointcut` 어노테이션으로 표현식을 분리하여 재사용 가능.

```java
@Pointcut("execution(* com.example.service..*(..))")
private void allServiceMethods() {}

@Before("allServiceMethods()")
public void logBefore() { /* ... */ }

@After("allServiceMethods()")
public void logAfter() { /* ... */ }
```

---

## 3. Spring AOP 설정 및 적용 실습

### 1단계: Aspect 클래스 작성 (`LoggingAspect.java`)

- `execution` Pointcut으로 API 패키지 내의 메서드 실행 전에 적용
- `within` Pointcut으로 도메인 패키지 내부 메서드 실행 전에 적용
- `@annotation` Pointcut으로 특정 어노테이션이 붙은 메서드 전에만 적용
- `JoinPoint` 활용으로 메서드의 상세 정보(이름, 파라미터) 로깅

### 2단계: AOP 적용 대상 서비스 작성 (`UserController.java`)

- `@Loggable` 어노테이션을 특정 메서드에만 붙여 `@annotation` Pointcut의 동작 확인

### 3단계: 실행 결과 로그 분석

- 각 Pointcut 표현식에 따라 어떤 로그가 찍히는지 분석하며 동작 이해

---

## 4. AOP 활용: 예외 처리, 로깅, 실행 시간 측정

### 예외 로깅: `@AfterThrowing` 으로 모든 에러 잡기

- Pointcut으로 지정된 메서드에서 **예외가 발생하여 던져졌을(throw) 때만** 동작
- `throwing` 속성으로 발생한 예외 객체를 Advice 메서드의 파라미터로 직접 전달

```java
@Slf4j
@Aspect
@Component
public class ExceptionLoggingAspect {
    @Pointcut("execution(* com.concert.bootcamp..service..*(..))")
    private void allServiceMethods() {}

    @AfterThrowing(pointcut = "allServiceMethods()", throwing = "exception")
    public void logServiceException(ServiceException exception) {
        log.error("Service Layer Exception: Code = [{}], Message = [{}]",
                exception.getCode(), exception.getMessage());
    }
}
```

### 실행 시간 측정: `@Around` 로 성능 모니터링하기

- `@Around` Advice는 메서드의 **실행 전과 후를 모두 제어** 할 수 있는 가장 강력한 Advice
- `ProceedingJoinPoint` 를 사용하여 원본 메서드를 직접 실행

```java
@Around("allServiceMethods()")
public Object measureExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
    long startTime = System.currentTimeMillis();
    Object result = joinPoint.proceed();
    long executionTime = System.currentTimeMillis() - startTime;
    log.info("'{}' 메서드 실행 시간: {}ms", joinPoint.getSignature().toShortString(), executionTime);
    return result;
}
```

### 주요 활용 사례

- **예외 로깅:** 시스템 전반에서 발생하는 예외를 통합 관리 (이메일, Slack 연동)
- **실행 시간 측정:** API 호출 또는 특정 비즈니스 로직의 실행 속도를 모니터링
- **트랜잭션 관리:** Spring의 `@Transactional` 어노테이션 자체가 AOP를 활용한 대표적인 사례

---

## 5. 실습: `@Around`를 이용한 로직 처리 시간 측정

### 핵심 달성 목표

1. `@Around` Advice와 `ProceedingJoinPoint`의 동작 원리를 이해하고 실제 코드에 적용
2. AOP를 통해 핵심 비즈니스 로직의 수정 없이 성능 측정 부가 기능을 깔끔하게 추가
3. Pointcut 표현식을 사용하여 원하는 적용 대상을 정확하게 지정

---

# 2일차. 리팩토링과 클린코드

## 1. 개발자의 필수 역량, 리팩토링 마스터하기

### 리팩토링의 정의와 필요성

- **리팩토링(Refactoring):** 애플리케이션의 겉으로 보이는 동작은 그대로 유지한 채, **코드의 내부 구조를 개선** 하는 체계적인 과정
- **코드 악취(Code Smell)** 를 방치하면:
  - **유지보수 비용 증가:** 코드 이해에 오랜 시간이 걸리고, 작은 수정이 예상치 못한 버그를 만듦
  - **개발 속도 저하:** 새로운 기능을 추가하기가 어렵고 오래 걸림
  - **팀 협업 효율 감소:** 신규 팀원이 프로젝트에 적응하기 어려움

### 리팩토링의 핵심 목표와 실천 방법

#### 코드 품질 개선: 중복 제거 및 일관성 확보

- **메서드 추출 (Extract Method):** 여러 곳에서 반복되는 로직을 하나의 공통 메서드로 뽑아내어 재사용

#### 유지보수성 향상: 단일 책임 원칙 적용

- 하나의 클래스나 메서드가 너무 많은 일을 하면, 역할에 따라 분리

#### 효율적인 협업: 코드 가독성 향상

- **명확한 이름 짓기 (Rename):** 변수, 메서드, 클래스의 이름만으로 역할과 의도를 명확하게 파악

---

## 2. 리팩토링 기법 이해: 더 나은 코드를 향한 실천 가이드

### 메서드 추출 (Extract Method)

- **상황:** 하나의 메서드가 너무 길고 여러 작업을 수행 (Code Smell: **Long Method**)
- **목표:** 관련 있는 코드 덩어리를 별도의 메서드로 분리하여, 기존 메서드는 높은 수준의 요약처럼 보이게 함

```java
// [리팩토링 후]
@Transactional
public Order order(OrderRequest request) {
    Order order = createAndSaveOrder(request.getUserId());
    List<OrderItem> orderItems = createAndProcessOrderItems(request.getItems(), order);
    BigDecimal totalPrice = calculateTotalPrice(orderItems);
    order.setTotalPrice(totalPrice);
    return order;
}
```

### 클래스 분리 (Extract Class)

- **상황:** 하나의 클래스가 너무 많은 책임과 역할을 가지고 있어 비대해졌을 때 (Code Smell: **God Class**)
- **목표:** 클래스의 책임이 단일 책임 원칙(SRP)을 만족하도록 관련 있는 기능과 데이터를 별도의 클래스로 분리

### 상태와 행위: 함께? 혹은 따로? (도메인 모델링 관점)

#### 관점 1: 빈약한 도메인 모델 (Anemic Domain Model)

- 엔티티는 오직 데이터(상태)와 getter/setter만 가지고, 모든 비즈니스 로직(행위)은 서비스 클래스에서 처리
- **장점:** 로직이 서비스 계층에 모여있어 흐름 파악이 단순하고, 전통적인 절차적 프로그래밍에 익숙

#### 관점 2: 풍부한 도메인 모델 (Rich Domain Model)

- 엔티티가 자신의 데이터와 관련된 행위를 직접 메서드로 가지는 방식
- **장점:** 데이터와 로직이 한 곳에 모여있어 **응집도가 높고**, 서비스 코드가 간결

```java
// Rich Domain Model
@Entity
public class Order {
    OrderStatus status;

    public void cancelOrder() {
        if (this.status != OrderStatus.PENDING) {
            throw new ServiceException(ServiceExceptionCode.CANNOT_CANCEL);
        }
        this.status = OrderStatus.CANCELED;
    }
}
```

---

## 3. 클린코드: 좋은 코드를 넘어 위대한 코드로

### 클린코드의 3대 핵심 특징

#### 1) 명확한 네이밍 (Clear Naming)

- 변수, 메서드, 클래스의 이름만으로도 그 역할과 의도를 명확히 파악할 수 있어야 함
- **의도를 명확히 하라:** `process()` 대신 `approveOrderAndNotifyUser()`
- **일관성을 유지하라:** `customerId`라고 쓴 곳에서 `cId`나 `user_id`로 쓰지 않기
- **축약하지 마라:** `cnt`, `proc`, `reqDto` 같은 축약어 지양

#### 2) 중복 제거 (DRY: Don't Repeat Yourself)

- 동일하거나 유사한 코드가 여러 곳에 흩어져 있다면, 하나의 공통 메서드나 클래스로 추출

#### 3) 역할 분리 (SRP: Single Responsibility Principle)

- 하나의 클래스나 메서드는 오직 하나의 책임(역할)만 가져야 함

### 코드 품질이 프로젝트에 미치는 영향

- **개발 속도:** 깨끗하고 구조적인 코드는 변경의 두려움을 없애고 개발 속도를 빠르게 유지
- **버그 감소:** 역할이 명확하게 분리된 코드는 각 부분을 독립적으로 테스트하기 쉬움
- **협업 효율성:** 잘 작성된 코드는 그 자체로 훌륭한 문서 역할

---

## 4. 클린코드 작성 원칙: 읽기 쉽고 유지보수하기 좋은 코드 만들기

### 네이밍 규칙: "이름은 곧 정보다"

- **좋은 이름의 특징:**
  - 의도를 명확히 하라
  - 일관성을 유지하라
  - 축약하지 마라

### 단일 책임 원칙 (SRP): "한 놈만 팬다"

- 하나의 메서드, 하나의 클래스는 **오직 하나의 책임** 만 가져야 함
- 역할에 따라 메서드와 클래스를 적극적으로 분리

### 중복 코드 최소화 (DRY): "같은 말은 한 번만"

- 여러 곳에서 사용되는 동일한 로직은 별도의 공통 메서드로 추출

### 코드 가독성 향상: "미래의 나를 위한 배려"

- **적절한 공백과 줄 바꿈:** 서로 다른 역할의 코드 블록 사이에 한 줄의 공백
- **일관된 코드 정렬:** IDE의 코드 포맷터 생활화
- **짧은 메서드 유지:** 하나의 메서드는 한 화면에 들어오는 길이(보통 20줄 내외) 유지

---

## 5. 주석의 활용과 최소화: 좋은 코드의 목소리

> "코드로 의도를 표현하지 못할 때, 주석을 사용하라. 주석은 실패의 산물이다." - 로버트 C. 마틴

### 나쁜 주석

- **코드를 그대로 설명하는 주석:** 코드를 읽으면 알 수 있는 내용을 굳이 반복
- **거짓말을 하는 주석:** 코드가 수정될 때 주석은 잊히기 쉬움
- **의무적으로 다는 주석:** 의미 없이 추가된 주석

### 좋은 주석

- **의도를 설명하는 주석:** 왜 이렇게 코드를 작성해야만 했는지 배경을 설명
- **결과를 경고하는 주석:** 메서드 사용 시 발생할 수 있는 부작용을 경고
- **TODO 주석:** 앞으로 개선해야 할 부분을 메모

### 주석을 최소화하는 방법: 코드가 스스로 말하게 하라

- **명확한 이름 짓기 (Rename):** 변수나 메서드의 이름을 통해 코드의 의도를 명확히 전달
- **함수 추출 (Extract Function/Method):** 복잡한 조건식이나 코드 덩어리를, 그 의도를 설명하는 이름을 가진 함수로 추출

---

## 6. 실습: 구매(Order) 로직 리팩토링하기 / 주문 취소 기능 구현하기

### 핵심 달성 목표

1. **Long Method** Code Smell을 식별하고 **메서드 추출(Extract Method)** 기법 적용
2. **클래스 분리(Extract Class)** 기법을 통해 단일 책임 원칙(SRP)에 따라 클래스의 역할을 명확히 나누기
3. 복잡한 비즈니스 로직을 **단일 책임 원칙(SRP)** 에 따라 여러 **메서드와 클래스로 분리** 하여 설계
4. 트랜잭션의 부분적인 실패를 감지하고, 데이터의 상태(예: `FAILED`)를 기록하는 방법 이해
5. 도메인 로직을 역할(흐름 제어, 세부 처리)에 따라 **서비스 계층을 분리** 하여 코드의 가독성, 유지보수성, 테스트 용이성 향상

---

# 3일차. 단위 테스트 작성 연습

## 1. 단위 테스트(Unit Test): 내 코드의 가장 작은 조각 검증하기

### 단위 테스트란 무엇인가?

- **단위 테스트(Unit Test):** 애플리케이션을 구성하는 가장 작은 단위(주로 메서드 또는 클래스)가 의도한 대로 정확히 동작하는지를 **독립적** 으로 검증하는 테스트
- **핵심 원칙: "고립(Isolation)"** - 다른 컴포넌트나 외부 시스템에 의존하지 않고 오직 테스트 대상 코드만 고립시켜 검증
- 외부 의존성은 **가짜 객체(Mock Object)** 를 사용하여 대체

### 단위 테스트의 이점

1. **버그 조기 발견:** 작은 단위로 검증하므로 문제의 원인을 즉시 파악
2. **자신감 있는 리팩토링:** 단위 테스트 스위트는 코드의 동작을 보증하는 '안전망' 역할
3. **살아있는 문서 역할:** 테스트 케이스는 비즈니스 요구사항을 명확히 보여줌

### 단위 테스트 vs. 통합 테스트

| 구분 | 단위 테스트 (Unit Test) | 통합 테스트 (Integration Test) |
|---|---|---|
| 테스트 범위 | 개별 클래스, 메서드 (작은 조각) | 여러 모듈 간의 상호작용 (조립품) |
| 의존성 | 외부 시스템 의존 X (Mock 사용) | 데이터베이스, 외부 API 등 실제 의존성 포함 |
| 실행 속도 | 빠름 | 상대적으로 느림 |
| 목적 | 특정 기능의 논리적 정확성 검증 | 모듈 간 데이터 흐름과 연동 검증 |

---

## 2. JUnit 단위 테스트: 좋은 테스트를 작성하는 두 가지 패턴

### JUnit 테스트의 기본 구조

- `@Test` 어노테이션이 붙은 메서드는 JUnit이 실행해야 할 독립적인 테스트 케이스
- 테스트 메서드 네이밍: `메서드명_should_기대행위_when_조건`

### Arrange-Act-Assert (AAA) 패턴: "준비, 실행, 검증"

| 단계 | 설명 |
|---|---|
| **Arrange** (준비) | 테스트에 필요한 모든 객체와 데이터를 준비하고 설정 |
| **Act** (실행) | 핵심 메서드를 단 한 번 호출 |
| **Assert** (검증) | 실행 결과가 기대하는 값과 일치하는지 확인 |

### Given-When-Then (GWT) 패턴: "스토리텔링 테스트"

| 단계 | 설명 |
|---|---|
| **Given** (주어진 상황) | 테스트가 진행될 전제 조건과 환경을 설정 |
| **When** (어떤 행동을 하면) | 테스트할 실제 동작을 실행 |
| **Then** (이런 결과가 나와야 한다) | 행동의 결과를 검증 |

### AAA vs. GWT: 언제 무엇을 쓸까?

- 단순한 계산이나 유틸리티성 메서드 테스트: **AAA 패턴** 이 더 적합
- 복잡한 비즈니스 시나리오 검증, 요구사항을 명확히 전달하고 싶을 때: **GWT 패턴** 이 효과적

---

## 3. Mockito로 단위 테스트하기: 가짜 객체로 의존성 제어하기

### Mockito 테스트 환경 설정

```groovy
dependencies {
    testImplementation 'org.springframework.boot:spring-boot-starter-test'
    testImplementation 'org.mockito:mockito-junit-jupiter:5.12.0'
    mockitoAgent 'org.mockito:mockito-core:5.20.0@jar'
}
```

### 테스트 클래스 기본 설정: 어노테이션 활용

```java
@ExtendWith(MockitoExtension.class)
class OrderProcessServiceTest {
    @InjectMocks
    private OrderProcessService orderProcessService;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;
}
```

- `@ExtendWith(MockitoExtension.class)`: JUnit 5에게 Mockito 관련 기능 사용을 알려줌
- `@Mock`: 해당 필드를 가짜(Mock) 객체로 만듦
- `@InjectMocks`: `@Mock` 어노테이션이 붙은 객체들을 감지하여 테스트 대상 객체에 자동 주입

### Mock 객체와 Stubbing: 역할 구분하기

- **Mock 객체 (가짜 배우):** 실제 객체의 껍데기만 가진 '가짜 객체' 또는 '대리 배우'
- **Stubbing (대본 써주기):** Mock 객체에게 특정 메서드가 호출될 때 어떻게 행동해야 할지 미리 정해주는 행위
  - `when(...).thenReturn(...)` 구문을 사용

### Mockito 기본 사용법: `given-when-then` 과 함께하기

1. **given (준비):** `when(...).thenReturn(...)` 을 통해 Mock 객체의 행동(Stub)을 미리 정의
2. **when (실행):** 테스트할 실제 메서드를 호출
3. **then (검증):** 결과를 `Assertions`으로 검증하거나, `verify()`를 통해 Mock 객체의 특정 메서드가 예상대로 호출되었는지 확인

---

## 4. 좋은 단위 테스트 작성 패턴: 네이밍과 경계값 테스트

### 테스트 케이스 네이밍 규칙: "테스트는 살아있는 명세서다"

- **추천 네이밍 형식:** `메서드명_should_기대행위_when_조건`
- 예시:
  - `process_should_stockIsDecreased_when_productInStock`
  - `process_should_throwsNoSuchElementException_when_nonExistentProduct`
  - `process_should_stockBecomesZero_when_exactStockQuantity`

### 테스트 커버리지 높이기: 경계값과 예외 상황

#### 1. 경계 조건 테스트

- 입력값이 유효한 범위의 경계에 있거나 그 경계를 살짝 벗어났을 때 코드가 의도대로 동작하는지 검증
- **주요 테스트 대상:**
  - 숫자: `0`, `1`, 최댓값, 최솟값
  - 문자열: `null`, 빈 문자열(`""`), 공백만 있는 문자열(`" "`)
  - 컬렉션: 비어있는 리스트, 아이템이 하나만 있는 리스트

#### 2. 예외 상황 테스트

- 잘못된 입력값이나 비즈니스 규칙에 어긋나는 상황에서, 시스템이 의도한 대로 **예외(Exception)** 를 발생시키는지 검증
- **핵심 도구:** `assertThrows()` - JUnit 5에서 제공하며, 발생한 예외 객체를 반환받아 추가적인 검증 가능

---

## 5. 실습: 핵심 도메인 로직 단위 테스트 작성하기

### 목표

1. Mockito 없이, 순수한 도메인 객체(Entity)가 가진 비즈니스 로직을 직접 테스트
2. 성공 케이스뿐만 아니라, 재고 부족과 같은 비즈니스 예외 상황에 대한 테스트를 작성하여 코드의 안정성 향상
3. Service 계층의 복잡한 로직을 테스트하기 전에, 그 근간이 되는 **핵심 엔티티의 동작을 검증** 하는 것의 중요성 이해

### 주문 시, 상품 재고 관리 로직 검증 (Product 단위 테스트)

- **시나리오 1.1:** 정상적인 재고 감소 테스트 (현재 재고보다 적은 수량으로 감소 요청)
- **시나리오 1.2:** 재고 부족 실패 테스트 (현재 재고보다 많은 수량으로 감소 요청 시 예외 발생 확인)

---

# 4일차. 하네스 엔지니어링

## 1. 프롬프트 및 에이전트 하네스 기초

### 1.1 프롬프트 하네스의 개념 이해

**패러다임의 전환: 단순 프롬프팅에서 에이전트 제어 컨트롤(Harness)로**

- **단순 프롬프팅 (Old):** AI가 작성해 준 코드를 사람이 복사하여 개발 환경에 붙여넣는 수동적 방식
- **하네스 엔지니어링 (New):** AI 에이전트(Claude Code 등)가 스스로 전체 소스코드 아키텍처를 분석하고, 직접 파일을 생성/수정하며, 테스트 코드까지 실행해 성공 여부를 확인한 뒤 보고하는 자율적 방식

### 1.2 LLM 에이전트 프롬프트의 6대 핵심 구성 요소

| 구성 요소 | 설명 및 실전 예시 |
|---|---|
| **역할 (Role)** | AI의 페르소나를 정의. "당신은 10년 경력의 Spring Boot 전문 아키텍트입니다." |
| **컨텍스트 (Context)** | 에이전트가 처한 상황과 인프라 배경 설명 |
| **작업 (Task)** | 에이전트가 최종적으로 달성해야 하는 비즈니스 목표 명시 |
| **제약사항 (Constraints)** | 에이전트의 행동을 제한하는 '고삐' (아키텍처 규칙, 코딩 컨벤션 등) |
| **출력 형식 (Format)** | 결과물의 구조를 강제 (JSON, 마크다운 구조, 파일 시스템 반영 등) |
| **예시 (Few-Shot Examples)** | 1~2개의 고품질 코드 예시를 제공하여 컨벤션 준수율 극대화 |

### 1.3 에이전트(Agentic LLM) 프롬프팅 전략

#### 명확한 서열 지정을 통한 충돌 해결(Conflict Resolution Rule) 정책

- **Priority 1:** 시스템 보안 정책 및 데이터 정밀도
- **Priority 2:** 유저가 명시적으로 지시한 요구사항
- **Priority 3:** `.clauderules` 등에 정의된 프로젝트 코딩 컨벤션
- **Priority 4:** 성능 최적화 및 리팩토링 편의성

#### PRP 아키텍처 (3대 핵심 행동 양식)

1. **Proactive Planning (선제적 계획):** 코드를 수정하기 전 단계별 계획(Step-by-step Plan)을 수립하고 브리핑
2. **Risk Assessment (위험 평가):** 변경 사항이 기존 시스템에 미칠 사이드 이펙트를 미리 따져보는 아키텍처적 사고
3. **Persistence (끈기):** 에러 발생 시 로그를 분석하여 스스로 코드를 수정하고 다시 시도 (최소 3회)

---

## 2. 고급 프롬프트 제어 기법

### 2.1 구체성 및 명확성

- 에이전트에게 '무엇을(What)' 해야 하는지뿐만 아니라, **'어떻게(How)'** 해야 하는지 구체적인 제약 사항을 한 번에 주입해야 리팩토링 리소스를 줄일 수 있음

### 2.2 컨텍스트 주입 (Context Injection)

- 에이전트에게 [현재 정상 동작하는 코드] + [실패하는 상황/로그] + [최종 도달하고자 하는 비즈니스 목표]를 한 번에 주입(Context Injection)해야 정확한 진단과 안전한 리팩토링이 가능

### 2.3 X-Shot 러닝을 통한 패턴 최적화

| 방식 | 설명 |
|---|---|
| **Zero-Shot (제로-샷)** | 예시 0개. 곧바로 명령어나 질문만 던지는 방식 |
| **One-Shot (원-샷)** | 예시 1개. 정확한 입출력 예시를 딱 하나만 제공 |
| **Few-Shot (퓨-샷)** | 예시 여러 개 (2개 이상). 가장 강력한 패턴 학습 효과 |

### 2.4 에이전틱 CoT (Chain-of-Thought) 추론 유도

- 알고리즘 분석이나 복잡한 비즈니스 파이프라인의 병목 구간 해결을 요청할 때는 **사고 과정을 단계별로 쪼개어 출력** 하도록 강제

### 2.5 전문 페르소나 아키텍팅 (Role Playing)

- AI에게 단순한 'Java 개발자'가 아닌, 특정 영역의 최고 권위자 페르소나를 부여하면 답변의 깊이와 아키텍처적 관점이 달라짐

---

## 3. Claude Code 및 에이전트 도구 생태계

### 3.1 Claude Code 개요 및 핵심 기능

1. **터미널(CLI) 기반 에이전트 및 IDE 플러그인 생태계:**
   - Claude CLI: 터미널에서 `claude` 명령어로 실행되는 AI 에이전트
   - IDE 플러그인 생태계 (IntelliJ / VS Code): 에디터와 통합

2. **프로젝트 전반의 맥락(Context)과 파일 시스템 직접 제어 메커니즘:**
   - `build.gradle` 을 읽어 의존성 환경 파악
   - `application.yml` 을 분석해 데이터베이스 연결 설정 인지

3. **자동 완성(Tab-Completion)을 넘어선 자율적 태스크 수행 능력:**
   - "목표 중심 자율 수행(Goal-Oriented Autonomous Task execution)" 메커니즘으로 동작

### 3.2 개발 환경 구축 및 초기 설정

1. **Claude CLI 설치:** `npm install -g @anthropic-ai/claude-code` 또는 `brew install claude-code`
2. **API 인증 및 세션 연동:** `claude login`
3. **IntelliJ 플러그인 설치:** Marketplace에서 `Claude Code` 검색하여 설치
4. **프로젝트 인덱싱:** `claude init`

### 3.3 프로젝트 가이드라인 설정을 위한 `.clauderules` 마스터하기

`.clauderules` 는 프로젝트 루트 디렉터리에 위치시키는 설정 파일로, **"AI 에이전트를 위한 가상 온보딩 가이드북"** 역할을 함.

#### 실전 `.clauderules` 작성 가이드 (주요 항목)

- **environment:** Java 21 (LTS), Spring Boot 3.2.x 이상, PostgreSQL, Spring Data JPA
- **architecture_rules:** Controller -> Service -> Repository -> Entity 계층 구조
- **coding_conventions:** PascalCase(클래스), camelCase(메서드/변수), UPPER_SNAKE_CASE(상수)
- **jpa_conventions:** N+1 문제 방지를 위한 FetchType.LAZY 기본 설정, @Transactional 규칙 등
- **library_constraints:** Lombok 허용/금지 어노테이션 정의, @Autowired 필드 주입 금지
- **java_21_features:** record 타입 DTO, Pattern Matching, Text Blocks, Optional 반환 등
- **domain_specific_rules:** 커머스 비즈니스 로직 관련 규칙들

---

## 4. Claude Code 기반 커머스 실전 페어 프로그래밍

### 4.1 자율적 파일 생성 및 엔티티/레포지토리 구축

- `.clauderules` 가이드라인을 바탕으로 Product 엔티티 및 ProductStatus Enum 구조 설계
- Claude Code가 비즈니스 밸리데이션이 포함된 도메인 모델과 영속성 레이어를 직접 생성

### 4.2 복잡한 도메인 비즈니스 로직 구현

- 카테고리 계층 시스템 구조화 및 순환 참조 방지 설계
- Claude Code는 그래프 구조를 탐색할 수 있는 비즈니스 예외 계층을 스스로 인지하고 방어

### 4.3 에이전트 컨텍스트 레퍼런스(Context Reference) 활용 기법

- **특정 파일 및 소스코드 기반 API 컨트롤러 자율 구현:** `@Product.java`와 `@ProductService.java`를 기반으로 RESTful 사양에 부합하는 ProductController 생성
- **웹 서치 기능을 통한 공식 문서 기반 아키텍처 고도화:** 최신 프레임워크 연동 시 할루시네이션 방지

### 4.4 대규모 자율 리팩토링 (Multi-File Agentic Refactoring)

- 에이전트가 QueryDSL 컴포넌트를 설계하고 레포지토리에 주입하여 복잡한 동적 쿼리 파이프라인 조립

---

## 5. AI 주도적 엔지니어링 패턴 및 최적화

### 5.1 에이전트 기반 TDD (Test-Driven Development)

- 실패하는 테스트를 먼저 작성하고, 에이전트가 이를 통과시키는 코드를 자율적으로 생성

### 5.2 점진적 기능 고도화 (Incremental Enhancement)

- 기존 기능을 점진적으로 확장하면서 에이전트가 자율적으로 코드를 수정

### 5.3 성능 아키텍처 최적화 (N+1 문제 진단 및 해결)

- 에이전트가 N+1 쿼리 문제를 진단하고 Fetch Join, EntityGraph 등으로 최적화

### 5.4 코드 문서화 자동화

- 에이전트가 코드베이스를 분석하여 API 문서, README 등을 자동으로 생성

---

# 전체 핵심 요약

| 일차 | 주제 | 핵심 키워드 |
|---|---|---|
| **1일차** | Spring AOP 활용하기 | Aspect, Advice, Pointcut, JoinPoint, `@Around`, `@AfterThrowing`, 횡단 관심사 |
| **2일차** | 리팩토링과 클린코드 | Extract Method, Extract Class, SRP, DRY, 네이밍, 주석 최소화, Rich Domain Model |
| **3일차** | 단위 테스트 작성 연습 | JUnit, AAA/GWT 패턴, Mockito, Mock/Stubbing, 경계값 테스트, 예외 상황 테스트 |
| **4일차** | 하네스 엔지니어링 | 프롬프트 하네스, 6대 구성 요소, PRP 아키텍처, Claude Code, `.clauderules`, Few-Shot, CoT |