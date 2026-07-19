# Prometheus + Grafana 모니터링 구성 작업 정리

## 배경

Prometheus, Grafana를 활용한 서버 메트릭 시각화 요구사항 충족을 위해 아래 작업을 순차적으로 진행했다.

> **상태: ✅ 구현 완료** — 4개 서비스 모두 Prometheus 메트릭 수집 확인, Grafana 대시보드 정상 작동

---

## 작업 순서

### Step 1. 각 서비스 build.gradle에 의존성 추가

**대상 파일 (4개)**
- `user-service/build.gradle`
- `concert-service/build.gradle`
- `order-service/build.gradle`
- `payment-service/build.gradle`

**추가 내용**
```gradle
// Actuator + Prometheus
implementation 'org.springframework.boot:spring-boot-starter-actuator'
implementation 'io.micrometer:micrometer-registry-prometheus'
```

- `spring-boot-starter-actuator`: Spring Boot 애플리케이션의 상태, 메트릭 등을 HTTP 엔드포인트로 노출
- `micrometer-registry-prometheus`: Micrometer 메트릭을 Prometheus 형식으로 변환하여 `/actuator/prometheus` 엔드포인트 제공

---

### Step 2. 각 서비스 application.yml에 management 설정 추가

**대상 파일 (4개)**
- `user-service/src/main/resources/application.yml`
- `concert-service/src/main/resources/application.yml`
- `order-service/src/main/resources/application.yml`
- `payment-service/src/main/resources/application.yml`

**추가 내용**
```yaml
management:
  endpoints:
    web:
      exposure:
        include: prometheus,health,info,metrics
  endpoint:
    health:
      show-details: always
  prometheus:
    metrics:
      export:
        enabled: true
  metrics:
    tags:
      application: ${spring.application.name}
```

| 설정 | 역할 |
|------|------|
| `endpoints.web.exposure.include` | 외부에 노출할 Actuator 엔드포인트 지정 |
| `endpoint.health.show-details` | 헬스체크 상세 정보 표시 |
| `prometheus.metrics.export.enabled` | Prometheus 메트릭 내보내기 활성화 |
| `metrics.tags.application` | 메트릭에 서비스 이름 태그 추가 (Grafana에서 서비스 구분용) |

> Step 1~2 완료 후 `./gradlew compileJava`로 빌드 확인

---

### Step 3. Prometheus 설정 파일 생성

**생성 파일**: `monitoring/prometheus/prometheus.yml`

```yaml
global:
  scrape_interval: 15s
  evaluation_interval: 15s

scrape_configs:
  - job_name: 'spring-boot'
    metrics_path: '/actuator/prometheus'
    scrape_interval: 5s
    static_configs:
      - targets:
          - 'msa-user-service:8081'
          - 'msa-concert-service:8082'
          - 'msa-order-service:8083'
          - 'msa-payment-service:8084'
```

- `targets`의 호스트명은 docker-compose의 `container_name`을 사용 (Docker 내부 네트워크 통신)
- `metrics_path`는 Spring Boot Actuator가 노출하는 Prometheus 엔드포인트 경로

---

### Step 4. Grafana 데이터소스 프로비저닝 파일 생성

**생성 파일**: `monitoring/grafana/provisioning/datasources/datasource.yml`

```yaml
apiVersion: 1

datasources:
  - name: Prometheus
    type: prometheus
    access: proxy
    url: http://msa-prometheus:9090
    isDefault: true
    editable: true
```

- Grafana 기동 시 Prometheus를 기본 데이터소스로 자동 등록
- `url`은 Docker 내부 네트워크에서 Prometheus 컨테이너에 접근하는 주소

---

### Step 5. Grafana 대시보드 프로비저닝 설정 파일 생성

**생성 파일**: `monitoring/grafana/provisioning/dashboards/dashboard.yml`

```yaml
apiVersion: 1

providers:
  - name: 'default'
    orgId: 1
    folder: ''
    type: file
    disableDeletion: false
    editable: true
    options:
      path: /var/lib/grafana/dashboards
      foldersFromFilesStructure: true
```

- Grafana가 `/var/lib/grafana/dashboards` 경로에서 대시보드 JSON을 자동 로드하도록 설정

---

### Step 6. Grafana 대시보드 JSON 생성

**생성 파일**: `monitoring/grafana/dashboards/msa-dashboard.json`

대시보드에 포함되는 4개 패널:

| 패널 | PromQL | 설명 |
|------|--------|------|
| 서비스 Up/Down 상태 | `up{job="spring-boot"}` | 각 서비스 가동 여부 표시 |
| JVM 힙 메모리 사용량 | `jvm_memory_used_bytes{area="heap"}` | 서비스별 힙 메모리 사용량 추이 |
| HTTP 요청 수 | `rate(http_server_requests_seconds_count[1m])` | 분당 HTTP 요청 수 |
| HTTP 응답 속도 (평균) | `rate(http_server_requests_seconds_sum[1m]) / rate(http_server_requests_seconds_count[1m])` | 평균 응답 시간 |

---

### Step 7. docker-compose.yml에 Prometheus + Grafana 서비스 추가

**수정 파일**: `docker-compose.yml`

**추가할 서비스**
```yaml
prometheus:
  image: prom/prometheus:latest
  container_name: msa-prometheus
  ports:
    - "9090:9090"
  volumes:
    - ./monitoring/prometheus/prometheus.yml:/etc/prometheus/prometheus.yml
    - prometheus_data:/prometheus
  depends_on:
    - user-service
    - concert-service
    - order-service
    - payment-service
  restart: always

grafana:
  image: grafana/grafana:latest
  container_name: msa-grafana
  ports:
    - "3000:3000"
  environment:
    - GF_SECURITY_ADMIN_USER=admin
    - GF_SECURITY_ADMIN_PASSWORD=admin
  volumes:
    - grafana_data:/var/lib/grafana
    - ./monitoring/grafana/provisioning/datasources:/etc/grafana/provisioning/datasources
    - ./monitoring/grafana/provisioning/dashboards:/etc/grafana/provisioning/dashboards
    - ./monitoring/grafana/dashboards:/var/lib/grafana/dashboards
  depends_on:
    - prometheus
  restart: always
```

**volumes 섹션에 추가**
```yaml
volumes:
  prometheus_data:
  grafana_data:
```

---

## 검증 방법

1. **빌드 확인**
   ```bash
   ./gradlew compileJava
   ```

2. **컨테이너 기동**
   ```bash
   docker compose up -d
   ```

3. **Actuator 엔드포인트 확인**
   - `http://localhost:8081/actuator/prometheus` 접속 → Prometheus 형식의 메트릭 텍스트 출력 확인

4. **Prometheus 타겟 확인**
   - `http://localhost:9090/targets` 접속 → 4개 서비스 모두 State가 `UP`인지 확인
   - **참고**: user-service는 Spring Security가 `/actuator/**`를 차단하여 Prometheus 401 에러가 발생할 수 있음 → SecurityConfig의 `PERMIT_ALL_PATHS`에 `"/actuator/**"` 추가로 해결

5. **Grafana 대시보드 확인**
   - `http://localhost:3000` 접속 (admin / admin)
   - "MSA Monitoring Dashboard"가 자동으로 프로비저닝되어 있는지 확인

---

## 최종 디렉토리 구조

```
monitoring/
├── prometheus/
│   └── prometheus.yml
└── grafana/
    ├── provisioning/
    │   ├── datasources/
    │   │   └── datasource.yml
    │   └── dashboards/
    │       └── dashboard.yml
    └── dashboards/
        └── msa-dashboard.json
```
