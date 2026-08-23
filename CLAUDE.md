# CLAUDE.md

콘서트 예매 MSA 프로젝트 — Spring Boot 3.3.11 (Java 21) 기반 4개 마이크로서비스.

## Build & Run Commands

```bash
# Build all services
./gradlew build

# Build a single service
./gradlew :concert-service:build

# Run a single service locally (requires infra running)
./gradlew :concert-service:bootRun

# Run all tests
./gradlew test

# Run tests for a single service
./gradlew :concert-service:test

# Run a single test class
./gradlew :concert-service:test --tests "com.concert.msa.project.domain.concert.service.ConcertAdminServiceTest"

# Start infrastructure (MySQL x4, Redis, Kafka)
docker compose up -d mysql-user mysql-concert mysql-order mysql-payment redis kafka

# Full stack via Docker
docker compose up -d --build

# Tear down with data reset
docker compose down -v
```

## Service Topology

| Service         | Port | DB Port | Database   |
|-----------------|------|---------|------------|
| user-service    | 8081 | 3306    | user_db    |
| concert-service | 8082 | 3308    | concert_db |
| order-service   | 8083 | 3309    | order_db   |
| payment-service | 8084 | 3310    | payment_db |

Shared infra: Redis (port 6380), Kafka (port 9092).

## Frontend (concert-front)

React 19 + Vite 8 + TypeScript + Tailwind CSS 4. `npm run dev`로 http://localhost:3000에서 실행.

```bash
cd concert-front
npm install
npm run dev        # 개발 서버 (port 3000)
npx tsc --noEmit   # 타입 체크
```

Vite proxy로 `/api/*` 요청을 백엔드 서비스로 라우팅. 세션 기반 인증 (JSESSIONID 쿠키, `withCredentials: true`).

**좌석 선택 플로우**: 2단계 UI — 구역도(VenueMap)에서 구역 선택 후 해당 구역의 좌석 상세(SeatMap) 표시. hold된 좌석은 `heldSeatIds` ref로 추적하여 중복 API 호출 방지. 페이지 이탈 시 `PATCH /api/seats/:seatId/release`로 좌석 즉시 해제. 타이머는 백엔드 UTC 시간을 `parseUtcDate()`로 변환.

## Sub-Documents

| Document                                             | Description                                                     |
|------------------------------------------------------|-----------------------------------------------------------------|
| [.claude/architecture.md](.claude/architecture.md)   | 서비스 토폴로지, 통신 패턴, Kafka, 동시성 제어, 상태 전이, 핵심 플로우 |
| [.claude/conventions.md](.claude/conventions.md)     | 패키지 구조, DTO/Entity/Mapper 컨벤션, 예외 처리, 통신 패턴, 금지사항 |
| [.claude/test.md](.claude/test.md)                   | 테스트 프레임워크, 작성 패턴, 실행 명령, 커버리지 현황               |
| [.claude/api-spec.md](.claude/api-spec.md)           | 전체 API 엔드포인트 카탈로그 (4개 서비스)                          |
| [.claude/memory.md](.claude/memory.md)               | 프로젝트 결정사항, 서비스별 특이점, 인프라 주의사항                   |
| [docs/FRONTEND.md](docs/FRONTEND.md)                 | 프론트엔드 구현 계획, 페이지별 명세, Vite proxy 설정               |

## Agents

| Agent                                                                  | Trigger                                  |
|------------------------------------------------------------------------|------------------------------------------|
| [.claude/agents/code-reviewer.md](.claude/agents/code-reviewer.md)     | 코드 작업 완료 후 리뷰 요청 시 실행       |

### Workflow

- **코드 변경 후 리뷰**: 코드 작성이나 수정 작업이 끝나면, 사용자가 "리뷰해줘", "코드 검토해줘" 등으로 요청할 때 `code-reviewer` 에이전트를 실행하여 변경된 파일을 검토한다.
