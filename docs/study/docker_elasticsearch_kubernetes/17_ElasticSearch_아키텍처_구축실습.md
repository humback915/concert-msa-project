# 17. ElasticSearch 아키텍처, 구축실습

## 1. ElasticSearch란?

- Apache Lucene 기반의 **분산 검색 및 분석 엔진**
- JSON 기반 RESTful API 제공
- 대규모 데이터의 **실시간 검색, 분석, 저장**에 최적화
- ELK Stack(Elasticsearch + Logstash + Kibana)의 핵심 구성 요소

### RDBMS vs ElasticSearch 용어 비교

| RDBMS | ElasticSearch |
|---|---|
| Database | Index |
| Table | Type (7.x 이후 deprecated) |
| Row | Document |
| Column | Field |
| Schema | Mapping |
| SQL | Query DSL |

---

## 2. 핵심 아키텍처

### 클러스터 구성

```
Cluster
├── Node 1 (Master / Data)
│   ├── Index A - Shard 0 (Primary)
│   └── Index B - Shard 1 (Replica)
├── Node 2 (Data)
│   ├── Index A - Shard 1 (Primary)
│   └── Index B - Shard 0 (Replica)
└── Node 3 (Data)
    ├── Index A - Shard 0 (Replica)
    └── Index B - Shard 1 (Primary)
```

- **Cluster**: 하나 이상의 노드로 구성된 전체 시스템
- **Node**: ES 인스턴스 하나 (Master / Data / Ingest / Coordinating)
- **Index**: 문서의 논리적 그룹 (RDBMS의 Database에 해당)
- **Shard**: 인덱스를 분할한 물리적 단위 (Lucene 인덱스)
  - **Primary Shard**: 원본 데이터
  - **Replica Shard**: 복제본 (고가용성 + 검색 성능 향상)

### 노드 역할

| 역할 | 설명 |
|---|---|
| Master | 클러스터 상태 관리, 인덱스 생성/삭제 |
| Data | 데이터 저장, CRUD, 검색, 집계 수행 |
| Ingest | 문서 전처리 파이프라인 실행 |
| Coordinating | 요청 라우팅, 결과 병합 |

---

## 3. Docker Compose로 구축

### docker-compose.yml

```yaml
services:
  elasticsearch:
    image: docker.elastic.co/elasticsearch/elasticsearch:8.5.0
    container_name: elasticsearch
    environment:
      - discovery.type=single-node
      - xpack.security.enabled=false
      - "ES_JAVA_OPTS=-Xms512m -Xmx512m"
    ports:
      - "9200:9200"
    volumes:
      - esdata:/usr/share/elasticsearch/data
  kibana:
    image: docker.elastic.co/kibana/kibana:8.5.0
    container_name: kibana
    ports:
      - "5601:5601"
    depends_on:
      - elasticsearch
volumes:
  esdata:
    driver: local
```

### 주요 환경 변수

| 변수 | 설명 |
|---|---|
| `discovery.type=single-node` | 단일 노드 모드 (클러스터 탐색 비활성화) |
| `xpack.security.enabled=false` | 보안 기능 비활성화 (학습용) |
| `ES_JAVA_OPTS=-Xms512m -Xmx512m` | JVM Heap 크기 설정 |

### 실행 및 확인

```bash
docker compose up -d
curl -X GET "http://localhost:9200/_cluster/health?pretty"
```

---

## 4. 인덱스 관리

### 인덱스 생성 (Mapping 포함)

```bash
curl -X PUT "http://localhost:9200/sales" -H 'Content-Type: application/json' -d'
{
  "mappings": {
    "properties": {
      "date":     { "type": "date" },
      "product":  { "type": "keyword" },
      "price":    { "type": "double" },
      "quantity": { "type": "integer" }
    }
  }
}'
```

### 주요 필드 타입

| 타입 | 용도 |
|---|---|
| `text` | 전문 검색 (형태소 분석 O) |
| `keyword` | 정확한 값 매칭, 정렬, 집계 (형태소 분석 X) |
| `date` | 날짜/시간 |
| `integer`, `long` | 정수 |
| `double`, `float` | 실수 |
| `boolean` | 참/거짓 |

> `text` vs `keyword`: "Samsung Galaxy" → text는 "samsung", "galaxy"로 분리되어 검색 가능. keyword는 "Samsung Galaxy" 전체가 하나의 값.

### 인덱스 조회/삭제

```bash
# 인덱스 목록
curl -X GET "http://localhost:9200/_cat/indices?v"

# 매핑 확인
curl -X GET "http://localhost:9200/sales/_mapping?pretty"

# 인덱스 삭제
curl -X DELETE "http://localhost:9200/sales"
```

---

## 5. 문서 CRUD

### Create (문서 생성)

```bash
# ID 지정
curl -X PUT "http://localhost:9200/sales/_doc/1" -H 'Content-Type: application/json' -d'
{
  "date": "2025-01-01",
  "product": "Laptop",
  "price": 1500,
  "quantity": 2
}'

# ID 자동 생성
curl -X POST "http://localhost:9200/sales/_doc" -H 'Content-Type: application/json' -d'
{
  "date": "2025-02-01",
  "product": "Smartphone",
  "price": 800,
  "quantity": 5
}'
```

### Read (문서 조회)

```bash
# ID로 조회
curl -X GET "http://localhost:9200/sales/_doc/1?pretty"

# 전체 검색
curl -X GET "http://localhost:9200/sales/_search?pretty"
```

### Update (문서 수정)

```bash
curl -X POST "http://localhost:9200/sales/_update/1" -H 'Content-Type: application/json' -d'
{
  "doc": {
    "price": 1400
  }
}'
```

### Delete (문서 삭제)

```bash
curl -X DELETE "http://localhost:9200/sales/_doc/1"
```

---

## 6. Bulk API (대량 데이터 삽입)

```bash
curl -X POST "http://localhost:9200/sales/_bulk" -H 'Content-Type: application/json' -d'
{"index":{"_id":"1"}}
{"date":"2025-01-01","product":"Laptop","price":1500,"quantity":2}
{"index":{"_id":"2"}}
{"date":"2025-02-02","product":"Smartphone","price":800,"quantity":5}
{"index":{"_id":"3"}}
{"date":"2025-03-03","product":"Tablet","price":600,"quantity":3}
'
```

### Bulk 형식 규칙

- 각 줄은 `\n`으로 끝나야 함
- 마지막에 빈 줄 필수
- action 줄과 source 줄이 한 쌍
- action: `index`, `create`, `update`, `delete`

### 파일로 Bulk 삽입

```bash
curl -X POST "http://localhost:9200/sales/_bulk" \
  -H 'Content-Type: application/json' \
  --data-binary @sales_bulk.json
```

---

## 7. 기본 검색 (Query DSL)

### match 쿼리 (전문 검색)

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty" -H 'Content-Type: application/json' -d'
{
  "query": {
    "match": {
      "product": "Laptop"
    }
  }
}'
```

### term 쿼리 (정확한 값 매칭)

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty" -H 'Content-Type: application/json' -d'
{
  "query": {
    "term": {
      "product": "Laptop"
    }
  }
}'
```

### range 쿼리 (범위 검색)

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty" -H 'Content-Type: application/json' -d'
{
  "query": {
    "range": {
      "price": {
        "gte": 500,
        "lte": 1500
      }
    }
  }
}'
```

### match vs term

| | match | term |
|---|---|---|
| 분석기 적용 | O (토큰화) | X (정확한 값) |
| 적합한 필드 | text | keyword, 숫자, 날짜 |
| 예시 | "laptop" → "Laptop" 매칭 | "Laptop" → 정확히 "Laptop"만 |

---

## 8. 트러블슈팅

### 이슈 1: `docker-compose` 명령어를 찾을 수 없음

**증상**
```
zsh: command not found: docker-compose
```

**원인**: 최신 Docker Desktop에서 `docker-compose`(v1, Python 기반)이 제거되고, `docker compose`(v2, Go 기반)로 통합됨.

**해결**
```bash
# v1 (deprecated)
docker-compose up -d

# v2 (현재 표준)
docker compose up -d
```

---

### 이슈 2: 클러스터 상태 RED — 디스크 부족

**증상**
```bash
curl -X GET "http://localhost:9200/_cluster/health?pretty"
# "status" : "red"
# "unassigned_shards" : N
```

**원인 확인**
```bash
curl -s 'http://localhost:9200/_cluster/allocation/explain?pretty'
```

출력 중 핵심:
```
"decider": "disk_threshold",
"decision": "NO",
"explanation": "the node is above the high watermark cluster setting
[cluster.routing.allocation.disk.watermark.high=90%], having less than the
minimum required [5.8gb] free space, actual free: [2.2gb], actual used: [96.2%]"
```

ES는 디스크 사용량이 90%를 넘으면 shard 할당을 거부한다.

**해결 방법 A: Docker 디스크 정리 (근본적 해결)**
```bash
docker image prune -a -f       # 미사용 이미지 삭제
docker builder prune -f         # 빌드 캐시 삭제
docker volume prune -f          # 미사용 볼륨 삭제
docker system df                # 전체 디스크 사용량 확인
```

**해결 방법 B: disk threshold 비활성화 (임시 해결)**
```bash
curl -X PUT "http://localhost:9200/_cluster/settings" \
  -H 'Content-Type: application/json' -d'
{
  "transient": {
    "cluster.routing.allocation.disk.threshold_enabled": false
  }
}'
```

> 주의: `transient` 설정은 ES 재시작 시 초기화됨.

**원복 (threshold 다시 활성화)**
```bash
curl -X PUT "http://localhost:9200/_cluster/settings" \
  -H 'Content-Type: application/json' -d'
{
  "transient": {
    "cluster.routing.allocation.disk.threshold_enabled": null
  }
}'
```

---

### 이슈 3: 클러스터 상태 YELLOW — 단일 노드에서 replica 할당 불가

**증상**
```bash
curl -X GET "http://localhost:9200/_cluster/health?pretty"
# "status" : "yellow"
# "unassigned_shards" : N
```

**원인**: 단일 노드(1 data node)에서 `number_of_replicas: 1`인 인덱스가 있으면, replica shard를 배치할 다른 노드가 없어서 yellow 상태가 됨.

**해결**
```bash
# 모든 기존 인덱스의 replica를 0으로 변경
curl -X PUT "http://localhost:9200/_settings" \
  -H 'Content-Type: application/json' -d'
{
  "index": {
    "number_of_replicas": 0
  }
}'

# 향후 생성되는 인덱스도 replica 0으로 설정하는 템플릿
curl -X PUT "http://localhost:9200/_template/default_template" \
  -H 'Content-Type: application/json' -d'
{
  "index_patterns": ["*"],
  "settings": {
    "number_of_replicas": 0
  }
}'
```

---

### 이슈 4: `PUT /index` 시 `resource_already_exists_exception`

**증상**
```bash
curl -X PUT "http://localhost:9200/sales" -H 'Content-Type: application/json' -d'...'
# {"error":{"type":"resource_already_exists_exception","reason":"index [sales/...] already exists"}}
```

**원인**: Docker Compose에서 `esdata` 볼륨이 이전 세션의 데이터를 유지하고 있어서, 이전에 생성한 인덱스가 그대로 남아있음.

**해결**
```bash
# 방법 1: 기존 인덱스 삭제 후 재생성
curl -X DELETE "http://localhost:9200/sales"
curl -X PUT "http://localhost:9200/sales" -H 'Content-Type: application/json' -d'...'

# 방법 2: 볼륨까지 완전 초기화
docker compose down -v
docker compose up -d
```

---

## 9. 유용한 진단 명령어 모음

```bash
# 클러스터 상태 확인
curl -X GET "http://localhost:9200/_cluster/health?pretty"

# 인덱스 목록 및 상태
curl -X GET "http://localhost:9200/_cat/indices?v"

# shard 할당 상태
curl -X GET "http://localhost:9200/_cat/shards?v"

# shard 할당 실패 원인 분석
curl -X GET "http://localhost:9200/_cluster/allocation/explain?pretty"

# 노드 디스크 사용량
curl -X GET "http://localhost:9200/_cat/allocation?v"

# 클러스터 설정 확인
curl -X GET "http://localhost:9200/_cluster/settings?pretty&include_defaults=true"
```
