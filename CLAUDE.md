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

## Sub-Documents

| Document                                             | Description                                                     |
|------------------------------------------------------|-----------------------------------------------------------------|
| [.claude/architecture.md](.claude/architecture.md)   | 서비스 토폴로지, 통신 패턴, Kafka, 동시성 제어, 상태 전이, 핵심 플로우 |
| [.claude/conventions.md](.claude/conventions.md)     | 패키지 구조, DTO/Entity/Mapper 컨벤션, 예외 처리, 통신 패턴, 금지사항 |
| [.claude/test.md](.claude/test.md)                   | 테스트 프레임워크, 작성 패턴, 실행 명령, 커버리지 현황               |
| [.claude/api-spec.md](.claude/api-spec.md)           | 전체 API 엔드포인트 카탈로그 (4개 서비스)                          |
| [.claude/memory.md](.claude/memory.md)               | 프로젝트 결정사항, 서비스별 특이점, 인프라 주의사항                   |

## Agents

| Agent                                                                  | Trigger                                  |
|------------------------------------------------------------------------|------------------------------------------|
| [.claude/agents/code-reviewer.md](.claude/agents/code-reviewer.md)     | 코드 작업 완료 후 리뷰 요청 시 실행       |

### Workflow

- **코드 변경 후 리뷰**: 코드 작성이나 수정 작업이 끝나면, 사용자가 "리뷰해줘", "코드 검토해줘" 등으로 요청할 때 `code-reviewer` 에이전트를 실행하여 변경된 파일을 검토한다.
