# 13. HTTP세션, Redis, 인증, 캐싱
## HTTP Session & Redis 기반 인증/캐싱 시스템 구현

---

## 목차

1. [1일차 - HTTP Session과 Session Clustering](#1일차---http-session과-session-clustering)
2. [2일차 - 인메모리 저장소 및 Redis 데이터 타입](#2일차---인메모리-저장소-및-redis-데이터-타입)
3. [3일차 - Redis 캐싱 전략 실습](#3일차---redis-캐싱-전략-실습)
4. [4일차 - Redis를 활용한 사용자 인증](#4일차---redis를-활용한-사용자-인증)
5. [코드 수정 내역 (버그 픽스)](#코드-수정-내역-버그-픽스)
6. [프로젝트 구조](#프로젝트-구조)

---

## 1일차 - HTTP Session과 Session Clustering

### HTTP Stateless 특성

HTTP는 **무상태(Stateless)** 프로토콜로, 각 요청은 완전히 독립적으로 처리된다.

- **장점**: 서버가 이전 요청을 기억할 필요가 없어 처리 부담이 적고 빠름
- **단점**: 로그인 상태, 장바구니 등 상태(State)를 유지하기 어려움

### 세션(Session) 작동 원리

```
1. 클라이언트 최초 요청
2. 서버 → 고유 세션 ID 생성 및 서버 저장
3. 서버 → 클라이언트에 JSESSIONID 쿠키 전달
4. 이후 요청마다 클라이언트가 JSESSIONID 쿠키를 함께 전송
5. 서버 → 세션 ID로 저장된 사용자 상태 조회
```

**세션 장점**: 상태 유지, 보안성(민감 정보가 서버에 저장), 효율성
**세션 단점**: 스케일링 이슈, 분산 환경 복잡성, 서버 재시작 시 데이터 유실 위험

### 세션 관리 방식 비교

| 방식 | 특징 | 장점 | 단점 | 사용 사례 |
|------|------|------|------|---------|
| **로컬 관리** | 서버 메모리에 세션 저장 | 구현 간단, 빠른 접근 | 다중 서버 부적합, 데이터 유실 위험 | 단일 서버 애플리케이션 |
| **중앙 집중 관리** | Redis 등 별도 저장소 | 서버 간 공유 가능, 데이터 유지 | 중앙 저장소 의존, 성능 부담 | 대규모 시스템, 다중 서버 환경 |
| **분산 관리** | 세션 데이터를 여러 서버에 복제 | 데이터 신뢰성, 가용성, 확장성 | 복제 비용, 데이터 일관성 문제 | 고가용성 요구 시스템 |

### 세션 클러스터링 전략 비교

| 방식 | 특징 | 장점 | 단점 | 적용 사례 |
|------|------|------|------|---------|
| **Sticky Session** | 동일 사용자 요청을 항상 동일 서버로 | 구현 간단, 빠른 성능 | 서버 과부하, 확장성 제한, 장애 시 유실 | 소규모 시스템 |
| **Session Replication** | 서버 간 세션 데이터 복제 | 고가용성, 서버 장애에도 유지 | 성능 저하, 복잡성 증가 | 대규모 시스템, 금융·전자상거래 |
| **Centralized Store** | Redis 등 중앙 저장소에 저장 | 데이터 일관성, 확장성 | 중앙 저장소 장애 시 전체 영향 | 글로벌 웹앱, API 게이트웨이 |

### 1일차 구현 코드

**application.yml 세션 쿠키 설정**

```yaml
server:
  port: 8080
  servlet:
    session:
      cookie:
        http-only: true
```

**HttpSession 기반 카테고리 캐시 (CategoryController)**

```java
@GetMapping("/caches")
public ApiResponse<List<CategoryResponse>> findAllByCaches(HttpSession httpSession) {
    final String CATEGORY_CACHE_KEY = "cachedCategoriesJson";
    String cachedCategoriesJson = (String) httpSession.getAttribute(CATEGORY_CACHE_KEY);

    if (cachedCategoriesJson == null) {
        List<CategoryResponse> freshCategories = categoryService.findAll();
        httpSession.setAttribute(CATEGORY_CACHE_KEY, JsonUtil.toJson(freshCategories));
        return ApiResponse.ok(freshCategories);
    } else {
        List<CategoryResponse> cachedCategories = JsonUtil.fromJsonList(
            cachedCategoriesJson, CategoryResponse.class);
        return ApiResponse.ok(cachedCategories);
    }
}
```

**HttpSession 기반 로그인/로그아웃 (도메인 AuthController)**
> ⚠️ Week 1 학습용 단순 구현체. 경로: `POST /api/auth/session/login`

```java
@PostMapping("/login")
public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request,
    HttpSession httpSession) {
    LoginResponse response = authService.login(request);
    httpSession.setAttribute("userId", response.getUserId());
    httpSession.setAttribute("email", response.getEmail());
    return ApiResponse.ok(response);
}

@GetMapping("/logout")
public ApiResponse<Void> logout(HttpSession httpSession) {
    httpSession.invalidate();
    return ApiResponse.ok();
}

@GetMapping("/status")
public ApiResponse<LoginResponse> status(HttpSession httpSession) {
    Long userId = (Long) httpSession.getAttribute("userId");
    String email = (String) httpSession.getAttribute("email");
    if (ObjectUtils.isEmpty(userId) && ObjectUtils.isEmpty(email)) {
        throw new DomainException(DomainExceptionCode.NOT_FOUND_USER);
    }
    return ApiResponse.ok(authService.getLoginInfo(userId, email));
}
```

---

## 2일차 - 인메모리 저장소 및 Redis 데이터 타입

### 인메모리 저장소란?

데이터를 하드 디스크가 아닌 **RAM에 직접 저장**하는 방식. 읽기/쓰기 속도가 DB 대비 수십~수백 배 빠름.

**주요 활용**
- 캐싱 (자주 조회하는 데이터의 응답 속도 향상)
- 세션 관리 (로그인 상태 공유)
- 실시간 데이터 처리 (주식 시세, 게임 랭킹)

### Redis vs Memcached

| 특성 | Redis | Memcached |
|------|-------|-----------|
| **데이터 유형** | String, List, Hash, Set, Sorted Set | String, 숫자(단순 키-값) |
| **영속성 지원** | O (RDB Snapshot, AOF) | X (휘발성) |
| **분산 환경** | Redis Cluster로 고가용성 확보 | 기본 분산 캐싱 지원 |
| **성능** | 매우 빠름 | 극도로 빠름 |
| **메모리 효율** | 상대적으로 낮음 | 상대적으로 높음 |

### Docker로 Redis 실행

```bash
docker run -d --name redis-server -p 6379:6379 --restart always redis
```

### Gradle 의존성 추가

```groovy
dependencies {
    implementation 'org.springframework.session:spring-session-data-redis'
    implementation 'org.springframework.boot:spring-boot-starter-data-redis'
}
```

### application.yml Redis 설정

```yaml
spring:
  data:
    redis:
      host: localhost
      port: 6379
      password: # 비밀번호 없으면 비워둠
```

### Redis 세션 직렬화 설정 (SessionConfig.java)

```java
@Configuration
@EnableRedisHttpSession
public class SessionConfig {

    // Spring Security 객체 직렬화: Java 직렬화 방식 (Serializable 구현 필요)
    @Bean
    public RedisSerializer<Object> springSessionDefaultRedisSerializer() {
        return RedisSerializer.java();
    }

    // 일반 세션 데이터용 JSON 직렬화 (Spring Security 미사용 시 권장)
    // @Bean
    // public GenericJackson2JsonRedisSerializer springSessionDefaultRedisSerializer() {
    //     return new GenericJackson2JsonRedisSerializer();
    // }
}
```

> **주의**: Spring Security의 Authentication 객체를 세션에 저장할 때는 JSON 직렬화 대신
> Java 직렬화(`RedisSerializer.java()`)를 사용해야 한다. JSON 직렬화는 역직렬화 시 타입 정보 문제가 발생할 수 있음.

### Redis 데이터 타입 실습 (RedisDataStructureTest)

#### String

```java
// 기본 저장/조회
redisTemplate.opsForValue().set("user:123:session", "active");
String status = redisTemplate.opsForValue().get("user:123:session");

// 카운터 (증가/감소)
redisTemplate.opsForValue().increment("page:views");       // +1
redisTemplate.opsForValue().decrement("page:views");       // -1
redisTemplate.opsForValue().increment("item:likes", 5);    // +5
```

**활용**: 세션 상태, 조회수/좋아요 카운터, 단순 캐싱

#### List

```java
// LIFO 스택: leftPush로 삽입, leftPop으로 꺼냄
redisTemplate.opsForList().leftPushAll("tasks", "Task1", "Task2", "Task3");
// → 상태: [Task3, Task2, Task1]

// FIFO 큐: leftPush로 삽입, rightPop으로 꺼냄
String task = redisTemplate.opsForList().rightPop("tasks"); // Task1

// 전체 조회 (0 ~ -1 = 전체)
List<String> messages = redisTemplate.opsForList().range("chat:messages", 0, -1);
```

**활용**: 메시지 큐, 작업 대기열, 최근 활동 내역

#### Set

```java
// 중복 없는 데이터 저장 (중복 "User1"은 무시됨, 반환값: 3)
redisTemplate.opsForSet().add("event:participants", "User1", "User2", "User3", "User1");

// 집합 연산
Set<String> common  = redisTemplate.opsForSet().intersect("event1", "event2"); // 교집합
Set<String> all     = redisTemplate.opsForSet().union("event1", "event2");     // 합집합
Set<String> only1   = redisTemplate.opsForSet().difference("event1", "event2"); // 차집합
```

**활용**: 고유 사용자 목록, 태그 관리, 중복 방지

#### Hash

```java
// 필드-값 쌍 저장 (DB 레코드처럼 사용)
redisTemplate.opsForHash().put("user:profile:1", "name", "John Doe");
redisTemplate.opsForHash().put("user:profile:1", "email", "john@example.com");

// 특정 필드 조회
String name = (String) redisTemplate.opsForHash().get("user:profile:1", "name");

// 전체 조회
Map<Object, Object> profile = redisTemplate.opsForHash().entries("user:profile:1");
```

**활용**: 사용자 프로필, 상품 속성, 구조화된 객체 데이터

#### Sorted Set (ZSet)

```java
// 점수(Score)와 함께 저장 → 자동 오름차순 정렬
redisTemplate.opsForZSet().add("leaderboard", "Player1", 1500.0);
redisTemplate.opsForZSet().add("leaderboard", "Player2", 2000.0);

// 상위 N명 조회 (내림차순)
Set<String> top2 = redisTemplate.opsForZSet().reverseRange("leaderboard", 0, 1);

// 점수 업데이트
redisTemplate.opsForZSet().incrementScore("leaderboard", "Player1", 100.0);

// 점수 범위 조회
Set<String> inRange = redisTemplate.opsForZSet().rangeByScore("leaderboard", 1600.0, 1900.0);

// 순위 조회 (0부터, 오름차순 기준)
Long rank = redisTemplate.opsForZSet().rank("leaderboard", "Player3");
```

**활용**: 게임 리더보드, 인기 게시글 순위, 시간 기반 정렬 피드

### Redis 데이터 타입 요약

| 타입 | 주요 특징 | 활용 사례 |
|------|---------|---------|
| **String** | 단순 Key-Value, 숫자 증감 가능 | 세션 관리, 조회수 카운터, 캐싱 |
| **List** | 순서 유지, 양방향 입출력 | 작업 큐, 채팅 기록, 최근 활동 |
| **Set** | 중복 불허, 집합 연산 지원 | 고유 사용자, 태그, 친구 목록 |
| **Hash** | 필드-값 쌍 저장 | 사용자 프로필, 상품 속성 |
| **Sorted Set** | 점수 기반 자동 정렬 | 리더보드, 실시간 랭킹 |

---

## 3일차 - Redis 캐싱 전략 실습

### 캐싱이란?

자주 접근하는 데이터를 **임시 저장소에 미리 저장**하여 동일한 요청 시 빠르게 응답하는 기술.

**필요성**
- **속도 향상**: DB 쿼리/API 호출보다 수십~수백 배 빠름
- **부하 감소**: DB 요청 횟수를 줄여 시스템 안정성 향상
- **비용 절감**: 외부 API 중복 호출 방지

**주의사항**
- 데이터 일관성 문제 → TTL 설정으로 완화
- 메모리 용량 제한 → LRU/LFU 정책으로 관리
- 캐시 무효화 필요 → `redisTemplate.delete(key)`

### 캐싱 전략 비교

| 패턴 | 특징 | 주요 장점 | 주요 단점 | 적합 시나리오 |
|------|------|---------|---------|------------|
| **Cache-aside** | 앱이 캐시 먼저 확인, 없으면 DB 조회 후 저장 | 읽기 성능 최적화, 캐시 공간 효율 | Cache Miss 시 초기 지연, 불일치 가능 | 읽기 요청이 많은 시스템 |
| **Write-through** | 쓰기 시 캐시 + DB 동시 업데이트 | 강력한 데이터 일관성 | 쓰기 성능 저하 | 금융 거래, 재고 관리 |
| **Write-back** | 캐시만 먼저 쓰고 DB는 비동기 업데이트 | 최고의 쓰기 성능 | 데이터 손실 위험 (캐시 장애 시) | 쓰기 빈도가 높은 로그, 세션 |
| **Write-around** | DB에만 쓰고 캐시는 읽기 시 업데이트 | 쓰기에 캐시 영향 없음 | 쓰기 후 읽기 시 초기 지연 | 쓰기 많고 읽기는 나중에 처리 |

### Cache-Aside 패턴 구현 (CategoryService)

```java
@Transactional(readOnly = true)
public List<CategoryResponse> findAllForCacheAside() {
    // 1. Redis 캐시 조회
    String cachedCategories = redisTemplate.opsForValue().get(CACHE_KEY_CATEGORY);

    // 2. Cache Hit → JSON 역직렬화 후 반환
    if (!ObjectUtils.isEmpty(cachedCategories)) {
        log.info("Cache Hit: key={}", CACHE_KEY_CATEGORY);
        return JsonUtil.fromJsonList(cachedCategories, CategoryResponse.class);
    }

    // 3. Cache Miss → DB 조회
    log.info("Cache Miss: key={}, DB 조회 시작", CACHE_KEY_CATEGORY);
    List<CategoryResponse> categories = findAll();

    // 4. DB 결과를 Redis에 저장 (다음 요청부터 Cache Hit)
    if (!categories.isEmpty()) {
        redisTemplate.opsForValue().set(CACHE_KEY_CATEGORY, JsonUtil.toJson(categories));
    }
    return categories;
}
```

### Write-Through 패턴 구현 (CategoryService)

```java
@Transactional
public void saveWriteThrough(CategoryRequest request) {
    try {
        create(request);         // DB 저장
        updateCacheCategories(); // 캐시 동기 갱신 (DB 저장 직후 최신 상태 반영)
    } catch (Exception e) {
        log.error("Write-through 실패: {}", e.getMessage());
    }
}

private void updateCacheCategories() {
    List<CategoryResponse> categories = findAll();
    if (!categories.isEmpty()) {
        redisTemplate.opsForValue().set(CACHE_KEY_CATEGORY, JsonUtil.toJson(categories));
    }
}
```

### Write-Back 패턴 구현 (CategoryService)

```java
@Transactional
public void saveWriteBack(CategoryRequest request) {
    // 1. 기존 캐시 조회
    String cacheCategories = redisTemplate.opsForValue().get(CACHE_KEY_CATEGORY);
    List<CategoryResponse> categories = ObjectUtils.isEmpty(cacheCategories)
        ? new ArrayList<>()
        : JsonUtil.fromJsonList(cacheCategories, CategoryResponse.class);

    // 2. 새 항목을 캐시에 즉시 추가
    categories.add(CategoryResponse.builder()
        .name(request.getName()).childCategories(new ArrayList<>()).build());

    // 3. Redis에 즉시 저장 (응답 반환)
    redisTemplate.opsForValue().set(CACHE_KEY_CATEGORY, JsonUtil.toJson(categories));

    // 4. DB 저장은 비동기 처리
    saveToDatabaseAsync(request);
}

@Async
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void saveToDatabaseAsync(CategoryRequest request) {
    try {
        create(request);
    } catch (Exception e) {
        log.error("비동기 DB 저장 실패: {}", e.getMessage());
    }
}
```

> ⚠️ `@Async`를 사용하려면 `@EnableAsync`가 설정 클래스에 반드시 있어야 한다.
> 현재 프로젝트에서는 `ExamplePart3Application`에 `@EnableAsync` 추가가 필요하다. (미적용 시 동기 실행됨)

### Redis 성능 최적화

#### TTL (Time To Live) 설정

```java
// 1시간 TTL 설정
redisTemplate.opsForValue().set(CACHE_KEY_CATEGORY, cacheCategories, 1, TimeUnit.HOURS);
```

**Redis CLI에서 TTL 관련 명령어**

```bash
TTL mykey          # 남은 만료 시간(초) 조회
EXPIRE mykey 3600  # 1시간 후 만료 설정
PERSIST mykey      # 만료 시간 제거 (영구 저장)
```

#### 캐시 제거 정책 (Eviction Policy)

```bash
# Redis 최대 메모리 설정
CONFIG SET maxmemory 512mb

# 제거 정책 설정
CONFIG SET maxmemory-policy allkeys-lru   # 모든 키 중 가장 오래된 것 제거
CONFIG SET maxmemory-policy allkeys-lfu   # 모든 키 중 가장 덜 사용된 것 제거
CONFIG SET maxmemory-policy volatile-lru  # 만료 시간 있는 키만 LRU 적용

# 현재 정책 확인
CONFIG GET maxmemory-policy
```

| 정책 | 설명 |
|------|------|
| `noeviction` | 메모리 초과 시 쓰기 거부 (기본값) |
| `allkeys-lru` | 전체 키 중 가장 오랫동안 사용 안 된 것 제거 |
| `allkeys-lfu` | 전체 키 중 사용 빈도가 가장 낮은 것 제거 |
| `volatile-lru` | 만료 시간 설정된 키만 LRU 적용 |
| `volatile-ttl` | 만료 시간이 가장 짧은 키 우선 제거 |

---

## 4일차 - Redis를 활용한 사용자 인증

### 인메모리 저장소 데이터 영속성 문제

서버 재시작/장애 발생 시 RAM 데이터가 사라지는 문제를 Redis 영속성 옵션으로 해결한다.

#### RDB (Snapshot) 방식

```bash
# 60초마다 최소 1000개 키 변경 시 스냅샷 저장
CONFIG SET save "60 1000 300 10"
CONFIG GET save
```

| | 내용 |
|-|------|
| **장점** | 파일 크기 작음, 복구 속도 빠름 |
| **단점** | 스냅샷 주기 사이 변경 데이터 유실 가능 |

#### AOF (Append-Only File) 방식

```bash
CONFIG SET appendonly yes          # AOF 활성화
CONFIG SET appendfsync everysec    # 1초마다 동기화 (기본값 권장)
# CONFIG SET appendfsync always   # 모든 쓰기 시 동기화 (가장 안전, 느림)
# CONFIG SET appendfsync no       # OS에 위임 (가장 빠름, 위험)
```

| | 내용 |
|-|------|
| **장점** | 데이터 유실 최소화 (최대 1초치) |
| **단점** | 파일 크기 크고 쓰기 오버헤드 발생 |

> 최고 안정성이 필요할 때 **RDB + AOF 병행 사용** 권장

### Spring Security 설정 (SecurityConfig)

```java
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    public static final String[] SECURITY_EXCLUDE_PATHS = {
        "/public/**", "/api/swagger-ui/**", "/swagger-ui/**",
        "/v3/api-docs/**", "/actuator/**", "/favicon.ico",
        "/swagger-resources/**", "/api/auth/**"
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .securityContext(ctx -> ctx.securityContextRepository(securityContextRepository()))
            .sessionManagement(s -> s
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .maximumSessions(1)
                .maxSessionsPreventsLogin(false)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(SECURITY_EXCLUDE_PATHS).permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType("application/json;charset=UTF-8");
                    res.getWriter().write(objectMapper.writeValueAsString(
                        ApiResponse.<Void>builder()
                            .error(ApiResponse.Error.of("UNAUTHORIZED", "Authentication required"))
                            .build()));
                })
            );
        return http.build();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public AuthenticationManager authenticationManagerBean(AuthenticationConfiguration config)
        throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

**핵심 설정 설명**

| 설정 | 설명 |
|------|------|
| `csrf.disable()` | REST API는 CSRF 토큰 불필요 |
| `HttpSessionSecurityContextRepository` | SecurityContext를 HttpSession(→Redis)에 저장 |
| `SessionCreationPolicy.IF_REQUIRED` | 필요 시에만 세션 생성 |
| `maximumSessions(1)` | 동시 로그인 1개 제한 |
| `maxSessionsPreventsLogin(false)` | 새 로그인 허용 + 기존 세션 만료 |
| `formLogin.disable()` | REST API 환경에서 폼 로그인 불필요 |
| `authenticationEntryPoint` | 미인증 요청 시 JSON 형식 401 응답 반환 |

### CustomUserDetails & CustomUserDetailsService

```java
// Spring Security UserDetails 구현체 (Redis 직렬화를 위해 Serializable 구현 필수)
@Getter
public class CustomUserDetails implements UserDetails, Serializable {
    private static final long serialVersionUID = 1L;

    private final Long userId;
    private final String email;
    private final String password;

    public static CustomUserDetails from(User user) {
        return new CustomUserDetails(user.getId(), user.getEmail(), user.getPassword());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singleton(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override public String getUsername() { return email; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}
```

```java
// DB에서 사용자 정보를 로드하는 서비스 (Spring Security가 인증 시 호출)
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));
        return CustomUserDetails.from(user);
    }
}
```

### Spring Security 기반 AuthService (global.security.service)

```java
@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository; // final 필수!

    @Transactional
    public void register(RegistrationRequest request) {
        userRepository.save(User.builder()
            .name(request.getName())
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword())) // BCrypt 인코딩
            .build());
    }

    @Transactional
    public LoginResponse login(LoginRequest loginRequest,
        HttpServletRequest request, HttpServletResponse response) {
        // 1. 이메일+비밀번호 인증 (CustomUserDetailsService + BCrypt 검증)
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                loginRequest.getEmail(), loginRequest.getPassword())
        );

        // 2. SecurityContext 생성 및 인증 객체 설정
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        // 3. SecurityContext를 HttpSession(Redis)에 저장
        securityContextRepository.saveContext(context, request, response);

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return LoginResponse.builder()
            .userId(userDetails.getUserId())
            .email(userDetails.getEmail())
            .build();
    }
}
```

### Spring Security 기반 AuthController (global.security.controller)

```java
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody RegistrationRequest request) {
        authService.register(request);
        return ApiResponse.ok();
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest,
        HttpServletRequest request, HttpServletResponse response) {
        return ApiResponse.ok(authService.login(loginRequest, request, response));
    }

    @GetMapping("/status")
    public ApiResponse<LoginResponse> checkStatus(Authentication authentication) {
        // Spring Security가 SecurityContext에서 Authentication을 자동 주입
        if (authentication == null || !authentication.isAuthenticated()
            || authentication instanceof AnonymousAuthenticationToken) {
            throw new DomainException(DomainExceptionCode.NOT_FOUND_USER);
        }
        return ApiResponse.ok(authService.getLoginInfo(authentication));
    }

    @GetMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext(); // 현재 스레드의 SecurityContext 초기화
        HttpSession session = request.getSession(false); // 기존 세션만 조회
        if (session != null) {
            session.invalidate(); // Redis에 저장된 세션 삭제
        }
        return ApiResponse.ok();
    }
}
```

### 인증 흐름 다이어그램

```
[Client]
  │
  ├─ POST /api/auth/login (email + password)
  │       │
  │       ▼
  │   [AuthController.login()]
  │       │
  │       ▼
  │   [AuthService.login()]
  │       │
  │       ├─ authenticationManager.authenticate()
  │       │       │
  │       │       ▼
  │       │   [CustomUserDetailsService.loadUserByUsername()]
  │       │       │ → UserRepository.findByEmail()
  │       │       │ → BCryptPasswordEncoder.matches()
  │       │       └ → Authentication 객체 반환
  │       │
  │       ├─ SecurityContext 생성 및 Authentication 저장
  │       ├─ SecurityContextHolder.setContext()
  │       └─ securityContextRepository.saveContext() → Redis 저장
  │
  ◀── 응답: LoginResponse + Set-Cookie: JSESSIONID=...
  │
  ├─ GET /api/auth/status (Cookie: JSESSIONID=...)
  │       │
  │       ▼
  │   Spring Security 필터 체인
  │       │ → HttpSessionSecurityContextRepository
  │       │ → Redis에서 세션 조회
  │       │ → SecurityContextHolder에 Authentication 복원
  │       │
  │       ▼
  │   [AuthController.checkStatus(Authentication authentication)]
  │       └ → 인증된 사용자 정보 반환
  │
  └─ GET /api/auth/logout
          │
          ▼
      SecurityContextHolder.clearContext() + session.invalidate()
          └ → Redis 세션 삭제
```

---

## 코드 수정 내역 (버그 픽스)

### 1. `AuthService` - `securityContextRepository` `final` 누락

**파일**: `global/security/service/AuthService.java`

`@RequiredArgsConstructor`는 `final` 필드만 생성자 주입한다. `final`이 없으면 `null`이 주입되어 런타임에 NPE 발생.

```java
// ❌ 수정 전 - 주입 안 됨 (NPE 발생)
private SecurityContextRepository securityContextRepository;

// ✅ 수정 후 - 정상 주입
private final SecurityContextRepository securityContextRepository;
```

### 2. `UserRole.getRole()` - 하드코딩 버그

**파일**: `global/enums/UserRole.java`

`USER` 상수를 하드코딩하여 `ADMIN.getRole()`도 항상 `"ROLE_USER"`를 반환하는 버그.

```java
// ❌ 수정 전 - ADMIN.getRole() = "ROLE_USER" (버그!)
public String getRole() {
    return "ROLE_" + USER;
}

// ✅ 수정 후 - USER.getRole() = "ROLE_USER", ADMIN.getRole() = "ROLE_ADMIN"
public String getRole() {
    return "ROLE_" + this.name();
}
```

### 3. 두 AuthController 경로 충돌

**파일**: `domain/auth/controller/AuthController.java`

`domain` 패키지의 단순 세션 기반 컨트롤러와 `global.security` 패키지의 Spring Security 기반 컨트롤러가 모두 `/api/auth`를 사용하여 `AmbiguousMapping` 에러 발생.

```java
// ❌ 수정 전 - /api/auth로 두 컨트롤러 충돌
@RequestMapping("/api/auth")

// ✅ 수정 후 - Week 1 학습용 단순 세션 컨트롤러는 별도 경로 사용
@RequestMapping("/api/auth/session")
```

| 경로 | 컨트롤러 | 설명 |
|------|---------|------|
| `/api/auth/**` | `global.security.controller.AuthController` | Spring Security 기반 (Week 4, 운영 권장) |
| `/api/auth/session/**` | `domain.auth.controller.AuthController` | HttpSession 직접 관리 (Week 1, 학습용) |

---

## 프로젝트 구조

```
src/main/java/com/concert/msa/example_part_3/
│
├── ExamplePart3Application.java          # 메인 클래스 (@EnableAsync 추가 필요)
│
├── domain/
│   ├── auth/
│   │   ├── controller/AuthController.java    # 단순 세션 기반 (학습용, /api/auth/session)
│   │   ├── service/AuthService.java          # HttpSession 기반 서비스
│   │   ├── dto/request/LoginRequest.java
│   │   ├── dto/request/RegistrationRequest.java
│   │   ├── dto/response/LoginResponse.java
│   │   └── mapstruct/UserMapStruct.java
│   ├── category/
│   │   ├── controller/CategoryController.java  # 캐싱 패턴 API 엔드포인트
│   │   ├── service/CategoryService.java        # Cache-Aside / Write-Through / Write-Back
│   │   ├── entity/Category.java                # 계층형 카테고리 (self-reference)
│   │   ├── dto/request/CategoryRequest.java
│   │   └── dto/response/CategoryResponse.java
│   ├── product/
│   │   ├── controller/ProductController.java
│   │   ├── service/ProductService.java
│   │   └── entity/Product.java
│   └── user/
│       ├── entity/User.java
│       └── repository/UserRepository.java
│
└── global/
    ├── config/
    │   ├── SecurityConfig.java     # Spring Security 전역 설정
    │   └── SessionConfig.java      # @EnableRedisHttpSession, 직렬화 설정
    ├── security/
    │   ├── CustomUserDetails.java              # UserDetails + Serializable 구현
    │   ├── controller/AuthController.java      # Spring Security 기반 (/api/auth)
    │   └── service/
    │       ├── AuthService.java                # AuthenticationManager 기반 로그인
    │       └── CustomUserDetailService.java    # UserDetailsService 구현
    ├── enums/
    │   └── UserRole.java           # USER, ADMIN (getRole() = "ROLE_" + this.name())
    ├── exception/
    │   ├── DomainException.java
    │   ├── DomainExceptionCode.java
    │   └── GlobalExceptionHandler.java
    ├── response/
    │   └── ApiResponse.java
    └── util/
        └── JsonUtil.java           # ObjectMapper 기반 JSON 직렬화/역직렬화
```

### Docker 환경 구성

```bash
# MySQL 8.0
docker run --name spring-mysql -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=concert \
  --restart always -d mysql:8.0

# Redis
docker run -d --name redis-server -p 6379:6379 --restart always redis

# 컨테이너 상태 확인
docker ps

# Redis CLI 접속
docker exec -it redis-server redis-cli

# Redis 저장된 키 전체 조회
KEYS *

# Spring Session 세션 데이터 조회
HGETALL spring:session:sessions:<SESSION_ID>
```

### API 엔드포인트 목록

| Method | Path | 인증 | 설명 |
|--------|------|------|------|
| POST | `/api/auth/register` | 불필요 | 회원가입 |
| POST | `/api/auth/login` | 불필요 | 로그인 (JSESSIONID 발급) |
| GET | `/api/auth/status` | 필요 | 현재 로그인 상태 확인 |
| GET | `/api/auth/logout` | 필요 | 로그아웃 (세션 무효화) |
| POST | `/api/auth/session/register` | 불필요 | 회원가입 (단순 세션, 학습용) |
| POST | `/api/auth/session/login` | 불필요 | 로그인 (단순 세션, 학습용) |
| GET | `/api/auth/session/status` | 불필요 | 세션 상태 확인 (학습용) |
| GET | `/api/auth/session/logout` | 불필요 | 로그아웃 (학습용) |
| GET | `/api/categories` | 필요 | 카테고리 전체 조회 |
| GET | `/api/categories/cache-aside` | 필요 | Cache-Aside 패턴 조회 |
| POST | `/api/categories/write-through` | 필요 | Write-Through 패턴 저장 |
| POST | `/api/categories/write-back` | 필요 | Write-Back 패턴 저장 |

---

*작성일: 2026-04-06 ~ 2026-04-09*