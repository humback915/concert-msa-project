# Spring AOP 적용 계획

> 대상: order-service, payment-service, user-service
> 작성일: 2026-07-02

---

## 1. 현재 코드 분석 결과

### 1.1 로깅 패턴 불일치

| 서비스 | 메서드 | 시작 로깅 | 종료 로깅 |
|---|---|---|---|
| `PaymentService` | `confirmPayment` | 없음 | 있음 |
| `PaymentProcessService` | `createPendingPayment` | 없음 | 있음 |
| `PaymentAdminService` | `approveRefund` | 없음 | 있음 |
| `OrderInternalService` | `updateOrderItemRefundRequested` | 없음 | 있음 |
| `OrderService` | `createOrder` | 없음 | 없음 |
| `ReservationService` | `holdSeat` | 없음 | 없음 |
| `AuthService` | `signUp` / `login` | 없음 | 없음 |

- 메서드 시작 시점 로깅이 전혀 없음
- 종료 로깅도 일부 서비스에만 존재
- 예외 발생 시 로깅도 서비스마다 다름

### 1.2 외부 API 호출 에러 핸들링 중복

동일한 패턴(`try { 호출 } catch { log.error + throw DomainException }`)이 반복:

- `ConcertServiceClient.holdSeat()`
- `ConcertServiceClient.releaseSeat()`
- `PaymentProcessService.confirmTossPayment()`
- `PaymentAdminService.cancelTossPayment()`

### 1.3 성능 측정 코드 전무

외부 API(토스, Concert 서비스), Kafka 이벤트 발행, DB 트랜잭션 등 병목 가능성이 높은 구간에 실행 시간 측정이 없음.

### 1.4 코드 중복

| 중복 코드 | 위치 |
|---|---|
| `updateOrderItemStatus()` | `OrderService` + `OrderAdminService` 동일 메서드 |
| `findOrder()` | `OrderService` + `OrderAdminService` 동일 메서드 |
| `validateRefundableStatus()` | `PaymentRefundService` + `PaymentAdminService` 거의 동일 |

> 코드 중복은 AOP가 아닌 공통 컴포넌트 추출로 해결 (별도 리팩토링 대상)

---

## 2. AOP 적용 대상

### 2.1 서비스 메서드 실행 로깅 (`@ServiceLogging`)

**목적**: 전체 서비스의 입/출력 로깅을 일관되게 자동화하고, 수동 로깅 코드를 제거한다.

**커스텀 어노테이션**

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ServiceLogging {
    String description() default "";
}
```

**Aspect 구현**

```java
@Slf4j
@Aspect
@Component
public class ServiceLoggingAspect {

    @Around("@annotation(serviceLogging)")
    public Object logging(ProceedingJoinPoint joinPoint, ServiceLogging serviceLogging) throws Throwable {
        String className = joinPoint.getTarget().getClass().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        log.info("[{}#{}] 시작 | args={}", className, methodName, summarizeArgs(args));

        try {
            Object result = joinPoint.proceed();
            log.info("[{}#{}] 완료", className, methodName);
            return result;
        } catch (DomainException e) {
            log.warn("[{}#{}] 비즈니스 예외 | code={}, message={}",
                    className, methodName, e.getCode(), e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("[{}#{}] 시스템 예외 | {}", className, methodName, e.getMessage(), e);
            throw e;
        }
    }

    private String summarizeArgs(Object[] args) {
        return Arrays.stream(args)
                .map(arg -> {
                    if (arg instanceof HttpServletRequest) return "HttpServletRequest";
                    if (arg instanceof HttpServletResponse) return "HttpServletResponse";
                    if (arg instanceof HttpSession) return "HttpSession";
                    return String.valueOf(arg);
                })
                .collect(Collectors.joining(", "));
    }
}
```

**적용 대상 메서드**

| 서비스 | 메서드 | 기존 수동 로깅 제거 |
|---|---|---|
| `OrderService` | `createOrder` | - |
| `OrderService` | `cancelRequest` | - |
| `OrderService` | `refundRequest` | - |
| `OrderAdminService` | `cancelApprove` | - |
| `OrderAdminService` | `refundApprove` | - |
| `OrderInternalService` | `getOrderInfo` | - |
| `OrderInternalService` | `updateOrderItemRefundRequested` | `log.info` 1줄 제거 |
| `OrderInternalService` | `updateOrderItemRefunded` | `log.info` 1줄 제거 |
| `ReservationService` | `holdSeat` | - |
| `ReservationService` | `expireReservation` | `log.info` + `log.warn` 제거 |
| `PaymentService` | `preparePayment` | `log.info` 1줄 제거 |
| `PaymentService` | `confirmPayment` | `log.info` 1줄 제거 |
| `PaymentProcessService` | `createPendingPayment` | `log.info` 1줄 제거 |
| `PaymentProcessService` | `processRefundApproval` | `log.info` 1줄 제거 |
| `PaymentRefundService` | `requestRefund` | `log.info` 1줄 제거 |
| `PaymentAdminService` | `approveRefund` | `log.info` 1줄 제거 |
| `AuthService` | `signUp` | - |
| `AuthService` | `login` | - |
| `AuthService` | `logout` | - |

---

### 2.2 메서드 실행 시간 측정 (`@PerformanceMonitor`)

**목적**: 외부 API, Kafka, 트랜잭션 메서드의 실행 시간을 추적하고, 임계치 초과 시 WARN 레벨로 알린다.

**커스텀 어노테이션**

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface PerformanceMonitor {
    long warnThresholdMs() default 1000;
}
```

**Aspect 구현**

```java
@Slf4j
@Aspect
@Component
public class PerformanceMonitorAspect {

    @Around("@annotation(monitor)")
    public Object monitor(ProceedingJoinPoint joinPoint, PerformanceMonitor monitor) throws Throwable {
        String target = joinPoint.getTarget().getClass().getSimpleName()
                + "#" + joinPoint.getSignature().getName();

        long start = System.currentTimeMillis();
        try {
            return joinPoint.proceed();
        } finally {
            long elapsed = System.currentTimeMillis() - start;
            if (elapsed >= monitor.warnThresholdMs()) {
                log.warn("[SLOW] {} | {}ms (threshold: {}ms)", target, elapsed, monitor.warnThresholdMs());
            } else {
                log.debug("[PERF] {} | {}ms", target, elapsed);
            }
        }
    }
}
```

**적용 대상 메서드 및 임계치**

| 서비스 | 메서드 | 임계치 | 이유 |
|---|---|---|---|
| `PaymentService` | `confirmPayment` | 5000ms | 결제 전체 플로우 (토스 승인 포함) |
| `PaymentService` | `preparePayment` | 2000ms | 주문 서비스 조회 포함 |
| `PaymentProcessService` | `confirmTossPayment` | 3000ms | 외부 결제 API |
| `PaymentAdminService` | `approveRefund` | 3000ms | 토스 환불 + DB + Kafka |
| `ConcertServiceClient` | `holdSeat` | 2000ms | 서비스 간 REST 통신 |
| `ConcertServiceClient` | `releaseSeat` | 2000ms | 서비스 간 REST 통신 |
| `ReservationService` | `holdSeat` | 3000ms | Concert API + Redis + DB |
| `OrderService` | `createOrder` | 1000ms | DB 트랜잭션 |
| `PaymentEventPublisher` | `publish` (private→리팩토링 필요) | 1000ms | Kafka 전송 |

---

### 2.3 외부 API 호출 래핑 (`@ExternalApiCall`)

**목적**: 외부 API 호출부의 중복 try-catch + 로깅 패턴을 통합 제거한다.

**커스텀 어노테이션**

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ExternalApiCall {
    String serviceName();
}
```

**Aspect 구현**

```java
@Slf4j
@Aspect
@Component
public class ExternalApiAspect {

    @Around("@annotation(apiCall)")
    public Object handleExternalCall(ProceedingJoinPoint joinPoint, ExternalApiCall apiCall) throws Throwable {
        String method = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        log.info("[{}] {} 요청 | args={}", apiCall.serviceName(), method, Arrays.toString(args));

        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            long elapsed = System.currentTimeMillis() - start;
            log.info("[{}] {} 성공 | {}ms", apiCall.serviceName(), method, elapsed);
            return result;
        } catch (DomainException e) {
            throw e;
        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("[{}] {} 실패 | {}ms | error={}", apiCall.serviceName(), method, elapsed, e.getMessage());
            throw e;
        }
    }
}
```

**적용 전/후 비교 - ConcertServiceClient.holdSeat()**

적용 전 (26줄):

```java
public SeatHoldResponse holdSeat(Long seatId) {
    log.info("[Concert API] 좌석 hold 요청 - seatId={}", seatId);
    try {
        ApiResponse<SeatHoldResponse> response = restClient.patch()
                .uri("/api/seats/{seatId}/hold", seatId)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        if (response != null && response.getData() != null) {
            log.info("[Concert API] 좌석 hold 성공 - seatId={}, price={}", seatId, response.getData().getPrice());
            return response.getData();
        }
        log.warn("[Concert API] 좌석 hold 응답 없음 - seatId={}", seatId);
        throw new DomainException(DomainExceptionCode.SEAT_HOLD_FAILED);
    } catch (DomainException e) {
        throw e;
    } catch (Exception e) {
        log.error("[Concert API] 좌석 hold 실패 - seatId={}, error={}", seatId, e.getMessage());
        throw new DomainException(DomainExceptionCode.SEAT_HOLD_FAILED);
    }
}
```

적용 후 (12줄):

```java
@ExternalApiCall(serviceName = "ConcertService")
public SeatHoldResponse holdSeat(Long seatId) {
    ApiResponse<SeatHoldResponse> response = restClient.patch()
            .uri("/api/seats/{seatId}/hold", seatId)
            .retrieve()
            .body(new ParameterizedTypeReference<>() {});
    if (response == null || response.getData() == null) {
        throw new DomainException(DomainExceptionCode.SEAT_HOLD_FAILED);
    }
    return response.getData();
}
```

**적용 대상**

| 클래스 | 메서드 | serviceName |
|---|---|---|
| `ConcertServiceClient` | `holdSeat` | `"ConcertService"` |
| `ConcertServiceClient` | `releaseSeat` | `"ConcertService"` |
| `PaymentProcessService` | `confirmTossPayment` | `"TossPayments"` |
| `PaymentAdminService` | `cancelTossPayment` | `"TossPayments"` |

---

## 3. 복합 적용 예시

하나의 메서드에 여러 AOP 어노테이션을 조합할 수 있다:

```java
@ServiceLogging
@PerformanceMonitor(warnThresholdMs = 5000)
@Transactional
public PaymentResponse confirmPayment(PaymentConfirmRequest request) {
    // 순수 비즈니스 로직만 남김
}
```

---

## 4. 파일 구조

각 서비스 모듈의 `global/aop/` 패키지에 배치한다.

```
{service}/src/main/java/com/concert/msa/project/global/aop/
├── annotation/
│   ├── ServiceLogging.java
│   ├── PerformanceMonitor.java
│   └── ExternalApiCall.java
└── aspect/
    ├── ServiceLoggingAspect.java
    ├── PerformanceMonitorAspect.java
    └── ExternalApiAspect.java
```

> 3개 서비스가 공통으로 사용하는 경우, 별도 공통 모듈(common)로 추출하는 것도 고려.

---

## 5. 구현 우선순위

| 순위 | AOP | 효과 | 난이도 | 기존 코드 변경 |
|---|---|---|---|---|
| **1** | `@ServiceLogging` | 로깅 일관성 확보 + 수동 로깅 코드 제거 | 낮음 | 어노테이션 추가 + 기존 log 제거 |
| **2** | `@PerformanceMonitor` | 외부 API/Kafka 병목 구간 실시간 감지 | 낮음 | 어노테이션 추가만 |
| **3** | `@ExternalApiCall` | 외부 호출 중복 코드 제거 + 일관된 에러 처리 | 중간 | 기존 try-catch 제거 리팩토링 필요 |

---

## 6. AOP 대상이 아닌 항목 (별도 리팩토링)

아래 항목은 AOP보다 공통 컴포넌트 추출이 적합하다:

| 중복 코드 | 해결 방법 |
|---|---|
| `OrderService` + `OrderAdminService`의 `updateOrderItemStatus()`, `findOrder()` | `OrderCommandSupport` 공통 컴포넌트로 추출 |
| `PaymentRefundService` + `PaymentAdminService`의 `validateRefundableStatus()` | `PaymentProcessService`에 통합 |

---

## 7. 주의사항

- **Self-Invocation**: 같은 클래스 내부 호출은 프록시를 거치지 않아 AOP가 동작하지 않음. `private` 메서드에는 AOP 어노테이션 사용 불가.
- **어노테이션 순서**: `@Transactional`과 AOP 어노테이션이 함께 있을 때, `@Order` 어노테이션으로 Aspect 실행 순서를 명시해야 로깅이 트랜잭션 바깥에서 동작한다.
- **민감 정보 필터링**: `summarizeArgs()`에서 비밀번호, 결제 키 등 민감 정보가 로그에 노출되지 않도록 필터링 필요.