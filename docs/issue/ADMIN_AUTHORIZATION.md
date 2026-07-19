# 관리자 권한 검증 구현

## 문제

ADMIN 전용으로 설명된 API가 실제 권한 검증과 연결되어 있지 않았다.
Swagger 문서에는 `(ADMIN)`으로 표기되어 있지만, 인증되지 않은 사용자도 관리자 API를 호출할 수 있는 상태였다.

## 접근법 비교

### A안: 서비스별 Spring Security + @PreAuthorize (채택)

각 서비스에 Spring Security를 구성하고, Redis 공유 세션을 통해 SecurityContext를 로드한 뒤 `@PreAuthorize`로 권한을 검증한다.

**장점:**
- Spring Security의 표준 방식으로 검증 → 프레임워크 지원이 풍부
- `@PreAuthorize`는 선언적이고, 메서드/클래스 레벨 모두 적용 가능
- 401(미인증) / 403(권한 없음) 응답을 자동으로 구분
- Redis 세션을 이미 공유하고 있어 추가 인프라 불필요

**단점:**
- 각 서비스마다 SecurityConfig, SessionConfig, CustomUserDetails 등 보일러플레이트가 존재
- SecurityFilterChain이 모든 요청에 개입하므로 서비스 간 내부 호출도 인증 대상이 됨 → permitAll 설정 필요

### B안: 커스텀 AOP (어노테이션 + 인터셉터)

`@AdminOnly` 같은 커스텀 어노테이션을 만들고, AOP에서 세션의 role을 확인한다.

**장점:**
- Spring Security 의존성 없이 가볍게 구현 가능
- 서비스 간 호출에 영향이 없음

**단점:**
- 401/403 구분, CSRF, 세션 관리 등을 직접 구현해야 함
- Spring Security 생태계(테스트 지원, OAuth 확장 등) 활용 불가
- 보안 로직이 프레임워크가 아닌 애플리케이션 코드에 의존

### C안: API Gateway에서 권한 검증

API Gateway(Spring Cloud Gateway 등)에서 세션을 확인하고, 관리자 API 경로에 대해 역할을 검증한다.

**장점:**
- 각 서비스에 보안 설정이 불필요 → 중앙 집중식 관리
- 서비스 내부 코드 변경 최소화

**단점:**
- Gateway가 단일 장애점(SPOF)이 될 수 있음
- 경로 기반 검증은 세밀한 메서드 레벨 제어가 어려움
- 현재 아키텍처에 Gateway가 없으므로 도입 비용이 큼

## 선택 근거

현재 아키텍처에서는 Redis 세션을 이미 4개 서비스가 공유하고 있고, user-service에 Spring Security가 구성되어 있어 A안이 가장 자연스럽다. Gateway 도입 없이도 각 서비스에서 표준적인 방식으로 권한 검증이 가능하다.

## 적용 내역

| 서비스 | 변경 사항 |
|--------|-----------|
| concert-service | Spring Security + Redis Session 의존성 추가, SecurityConfig/SessionConfig/UserRole/CustomUserDetails 신규 생성, Admin 컨트롤러 6개에 `@PreAuthorize("hasRole('ADMIN')")` |
| order-service | `spring-security-core` → `spring-boot-starter-security`, SecurityConfig/SessionConfig 신규 생성, OrderAdminController 클래스 레벨 + CouponController.createCoupon() 메서드 레벨에 `@PreAuthorize` |
| payment-service | `spring-security-core` → `spring-boot-starter-security`, SecurityConfig/SessionConfig 신규 생성, PaymentAdminController 클래스 레벨에 `@PreAuthorize` |
