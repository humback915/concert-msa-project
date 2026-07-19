# [WIL] 10주차 - ELK Stack 종합정리

---

# Day 01 - ElasticSearch 아키텍처 이해 및 구축 실습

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

---
---

# Day 02 - ElasticSearch 데이터 집계 및 고급 검색 + Kibana 대시보드

## 1. Aggregation (집계)

ES의 집계는 SQL의 `GROUP BY` + 집계 함수와 유사하다. 크게 **Bucket Aggregation**과 **Metric Aggregation**으로 나뉜다.

### 집계 기본 구조

```json
{
  "size": 0,
  "aggs": {
    "집계_이름": {
      "집계_타입": { "field": "필드명" },
      "aggs": {
        "하위_집계_이름": {
          "집계_타입": { "field": "필드명" }
        }
      }
    }
  }
}
```

- `size: 0`: 개별 문서(hits)를 반환하지 않고 집계 결과만 받음
- `aggs` 안의 이름(`집계_이름`, `하위_집계_이름`)은 **사용자 지정** (자유롭게 명명 가능)
- `terms`, `sum`, `avg`, `date_histogram` 등은 **ES 문법**(예약어)

---

## 2. Bucket Aggregation (버킷 집계)

문서를 그룹(버킷)으로 분류한다. SQL의 `GROUP BY`에 해당.

### terms — 필드 값별 그룹핑

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty&size=0" \
  -H 'Content-Type: application/json' -d'
{
  "aggs": {
    "products": {
      "terms": { "field": "product" }
    }
  }
}'
```

SQL 대응: `SELECT product, COUNT(*) FROM sales GROUP BY product`

### date_histogram — 날짜 기반 구간 분류

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty&size=0" \
  -H 'Content-Type: application/json' -d'
{
  "aggs": {
    "monthly_sales": {
      "date_histogram": {
        "field": "date",
        "calendar_interval": "month"
      }
    }
  }
}'
```

주요 interval 옵션:
| interval | 설명 |
|---|---|
| `day` | 일별 |
| `week` | 주별 |
| `month` | 월별 |
| `quarter` | 분기별 |
| `year` | 연별 |

### range — 수치 범위별 그룹핑

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty&size=0" \
  -H 'Content-Type: application/json' -d'
{
  "aggs": {
    "price_ranges": {
      "range": {
        "field": "price",
        "ranges": [
          { "to": 500 },
          { "from": 500, "to": 1000 },
          { "from": 1000 }
        ]
      }
    }
  }
}'
```

---

## 3. Metric Aggregation (메트릭 집계)

숫자 필드에 대한 통계 계산. SQL의 집계 함수에 해당.

| 타입 | SQL 대응 | 설명 |
|---|---|---|
| `sum` | SUM() | 합계 |
| `avg` | AVG() | 평균 |
| `min` | MIN() | 최솟값 |
| `max` | MAX() | 최댓값 |
| `value_count` | COUNT() | 개수 |
| `stats` | - | 위 5가지를 한 번에 반환 |

### 예시: 제품별 총 매출

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty&size=0" \
  -H 'Content-Type: application/json' -d'
{
  "aggs": {
    "total_sales_per_product": {
      "terms": { "field": "product" },
      "aggs": {
        "total_sales": {
          "sum": { "field": "price" }
        }
      }
    }
  }
}'
```

SQL 대응:
```sql
SELECT product, SUM(price) AS total_sales
FROM sales
GROUP BY product
```

### 예시: 월별 평균 판매가

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty&size=0" \
  -H 'Content-Type: application/json' -d'
{
  "aggs": {
    "monthly": {
      "date_histogram": {
        "field": "date",
        "calendar_interval": "month"
      },
      "aggs": {
        "avg_price": {
          "avg": { "field": "price" }
        }
      }
    }
  }
}'
```

### 예시: stats로 한 번에 통계 조회

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty&size=0" \
  -H 'Content-Type: application/json' -d'
{
  "aggs": {
    "price_stats": {
      "stats": { "field": "price" }
    }
  }
}'
```

응답:
```json
{
  "price_stats": {
    "count": 10000,
    "min": 10.0,
    "max": 3000.0,
    "avg": 512.3,
    "sum": 5123000.0
  }
}
```

---

## 4. 고급 검색 (Bool Query)

여러 조건을 조합하여 검색한다.

### Bool Query 구조

```json
{
  "query": {
    "bool": {
      "must":     [],   // AND — 점수에 영향 O
      "filter":   [],   // AND — 점수에 영향 X (캐시됨, 더 빠름)
      "should":   [],   // OR
      "must_not": []    // NOT
    }
  }
}
```

### must vs filter

| | must | filter |
|---|---|---|
| 점수(score) 계산 | O | X |
| 캐싱 | X | O |
| 용도 | 관련도 순 정렬이 필요한 검색 | 정확한 조건 필터링 |

### 예시: electronics 카테고리에서 가격 500 이상인 제품 검색

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty" \
  -H 'Content-Type: application/json' -d'
{
  "query": {
    "bool": {
      "must": [
        { "match": { "category": "electronics" } }
      ],
      "filter": [
        { "range": { "price": { "gte": 500 } } }
      ]
    }
  }
}'
```

### 예시: 특정 지역 제외, 여러 조건 조합

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty" \
  -H 'Content-Type: application/json' -d'
{
  "query": {
    "bool": {
      "must": [
        { "match": { "category": "electronics" } }
      ],
      "should": [
        { "term": { "product": "Laptop" } },
        { "term": { "product": "Smartphone" } }
      ],
      "must_not": [
        { "term": { "region": "Seoul" } }
      ],
      "filter": [
        { "range": { "date": { "gte": "2025-01-01", "lte": "2025-06-30" } } }
      ]
    }
  }
}'
```

---

## 5. 검색 성능 분석 (Profile API)

쿼리 실행 계획을 확인하여 성능을 분석할 수 있다.

```bash
curl -X GET "http://localhost:9200/sales/_search?pretty" \
  -H 'Content-Type: application/json' -d'
{
  "profile": true,
  "query": {
    "match": { "product": "Laptop" }
  }
}'
```

응답에서 각 shard별 쿼리 실행 시간, 사용된 Lucene 쿼리 타입 등을 확인할 수 있다.

---

## 6. Kibana 대시보드 생성

### 접속

```
http://localhost:5601
```

### Data View (Index Pattern) 생성

1. **Stack Management** → **Data Views** (또는 Index Patterns)
2. **Create data view** 클릭
3. Name: `sales*`, Timestamp field: `date` 선택
4. Save

### Discover에서 로그 확인

1. 좌측 메뉴 → **Discover**
2. 상단에서 `sales*` Data View 선택
3. 시간 범위 조정 (예: Last 1 year)
4. KQL 필터 예시:
   - `product : "Laptop"`
   - `category : "electronics" and price > 1000`

### 시각화(Visualization) 생성

1. 좌측 메뉴 → **Visualize Library** → **Create visualization**
2. **Lens** 선택 (드래그 앤 드롭 방식)

#### 제품별 매출 Bar Chart

- Horizontal axis: `product` (Terms)
- Vertical axis: `price` (Sum)

#### 월별 매출 추이 Line Chart

- Horizontal axis: `date` (Date Histogram, monthly)
- Vertical axis: `price` (Sum)

#### 카테고리별 비율 Pie Chart

- Slice by: `category` (Terms)
- Size by: Count

### 대시보드 구성

1. 좌측 메뉴 → **Dashboard** → **Create dashboard**
2. **Add from library** → 만들어둔 시각화 추가
3. 드래그로 레이아웃 배치
4. 상단 시간 필터는 대시보드 전체에 적용됨
5. **Save** 클릭

---

## 7. 유용한 검색/집계 패턴 요약

### 검색과 집계 조합

```json
{
  "size": 0,
  "query": {
    "bool": {
      "filter": [
        { "term": { "category": "electronics" } },
        { "range": { "date": { "gte": "2025-01-01" } } }
      ]
    }
  },
  "aggs": {
    "monthly_revenue": {
      "date_histogram": {
        "field": "date",
        "calendar_interval": "month"
      },
      "aggs": {
        "revenue": { "sum": { "field": "price" } },
        "avg_price": { "avg": { "field": "price" } },
        "order_count": { "value_count": { "field": "price" } }
      }
    }
  }
}
```

> query로 대상을 필터링한 뒤, aggs로 집계하는 패턴. filter를 사용하면 점수 계산을 건너뛰어 성능이 좋다.

### 중첩 집계 (Nested Aggregation)

```
aggs (1단계: 카테고리별 그룹)
└── aggs (2단계: 각 카테고리 내 제품별 그룹)
    └── aggs (3단계: 각 제품의 매출 합계)
```

집계는 여러 단계로 중첩할 수 있으며, Bucket 안에 Metric 또는 또 다른 Bucket을 넣는 구조이다.

---

## 8. 트러블슈팅

### 이슈 1: Kubernetes에서 Pod Pending — StorageClass 불일치

**증상**
```bash
kubectl get pods -n logging
# elasticsearch-0   0/1   Pending
```

**원인 확인**
```bash
kubectl describe pod elasticsearch-0 -n logging
kubectl get sc
```

매니페스트에 `storageClassName: hostpath` (Docker Desktop 전용)로 되어 있으나, Minikube 클러스터에는 `standard`만 존재.

**해결**
```yaml
# 10-elasticsearch.yaml의 volumeClaimTemplates 부분
spec:
  storageClassName: standard   # Minikube
  # storageClassName: hostpath  # Docker Desktop
```

변경 후 재적용:
```bash
kubectl delete statefulset elasticsearch -n logging
kubectl delete pvc data-elasticsearch-0 -n logging
kubectl apply -f manifests/efk/
```

---

### 이슈 2: Kibana 기동 실패 — `.kibana` 인덱스 자동 생성 차단

**증상**
```bash
kubectl logs kibana-xxx -n logging
# [ERROR] Action failed with '[index_not_green_timeout] Timeout waiting for
# the status of the [.kibana_8.11.3_001] index to become 'green'
```

**원인**: Elasticsearch의 `action.auto_create_index` 설정이 `.kibana*` 패턴을 허용하지 않음.
```yaml
- name: action.auto_create_index
  value: "+logstash-*,+kube-*,-*"   # .kibana* 가 -* 에 의해 차단됨
```

**해결**
```yaml
- name: action.auto_create_index
  value: "+.kibana*,+logstash-*,+kube-*,-*"
```

---

## 9. Kubernetes 관련 진단 명령어

```bash
# Pod 상태 확인
kubectl get pods -n logging -o wide

# Pod 이벤트 확인 (Pending 원인 파악)
kubectl describe pod <pod-name> -n logging

# PVC 상태 확인
kubectl get pvc -n logging

# StorageClass 목록
kubectl get sc

# Pod 로그 확인
kubectl logs <pod-name> -n logging --tail=30
```

---
---

# Day 03 - Logstash 구성요소 이해 및 ELK 파이프라인 구성 실습

## 1. Logstash란?

- ELK Stack에서 **데이터 수집 및 변환**을 담당하는 파이프라인 엔진
- 다양한 소스에서 데이터를 수집(Input), 변환(Filter), 전송(Output)
- Plugin 기반 아키텍처로 확장성이 높음

### ELK Stack에서의 위치

```
[Data Sources] → [Logstash] → [Elasticsearch] → [Kibana]
 Beats/Apps/DBs    수집&변환      저장&검색        시각화
```

---

## 2. Logstash 파이프라인 구조

```
Input(수집)        Filter(변환)       Output(전송)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
file              grok              elasticsearch
beats             mutate            stdout
tcp/udp           date              file
kafka             json              kafka
stdin             drop
                  geoip
```

- **Input**: 데이터 소스에서 이벤트를 수집
- **Filter**: 수집된 데이터를 파싱, 변환, 가공
- **Output**: 변환된 데이터를 목적지로 전송

---

## 3. Input Plugin

### 주요 Input Plugin

| Plugin | 설명 | 용도 |
|---|---|---|
| `stdin` | 표준 입력 | 테스트/디버깅 |
| `file` | 파일 읽기 | 로그 파일 수집 |
| `beats` | Beats에서 수신 | Filebeat, Metricbeat 연동 |
| `tcp` | TCP 소켓 수신 | 네트워크 로그 수집 |
| `udp` | UDP 소켓 수신 | syslog 등 |
| `kafka` | Kafka 토픽 구독 | 대용량 로그 스트리밍 |
| `http` | HTTP 요청 수신 | Webhook, API 로그 |

### 설정 예시

```ruby
# file input
input {
  file {
    path => "/var/log/app/*.log"
    start_position => "beginning"
    sincedb_path => "/dev/null"
  }
}

# beats input
input {
  beats {
    port => 5044
  }
}

# tcp input
input {
  tcp {
    port => 5000
    codec => json
  }
}

# kafka input
input {
  kafka {
    bootstrap_servers => "kafka:9092"
    topics => ["app-logs"]
    group_id => "logstash-consumer"
    codec => json
  }
}
```

---

## 4. Filter Plugin

### 주요 Filter Plugin

| Plugin | 설명 | 용도 |
|---|---|---|
| `grok` | 정규식 기반 파싱 | 비정형 로그 파싱 |
| `mutate` | 필드 변환 | 필드 추가/삭제/이름변경/타입변환 |
| `date` | 날짜 파싱 | timestamp 필드 설정 |
| `json` | JSON 파싱 | JSON 문자열 → 구조화 데이터 |
| `dissect` | 구분자 기반 파싱 | 고정 패턴 로그 파싱 (grok보다 빠름) |
| `drop` | 이벤트 삭제 | 불필요한 로그 필터링 |
| `geoip` | IP → 위치 변환 | 지리적 분석 |

### 4.1 grok — 정규식 기반 로그 파싱

**패턴 문법**:
```
%{PATTERN_NAME:field_name}
```

**주요 기본 패턴**:

| 패턴 | 설명 | 예시 매칭 |
|---|---|---|
| `%{IP:client_ip}` | IP 주소 | 192.168.1.1 |
| `%{WORD:method}` | 단어 | GET, POST |
| `%{NUMBER:status}` | 숫자 | 200, 404 |
| `%{GREEDYDATA:message}` | 나머지 전체 | 아무 문자열 |
| `%{TIMESTAMP_ISO8601:timestamp}` | ISO 8601 타임스탬프 | 2025-01-01T10:30:00Z |
| `%{COMBINEDAPACHELOG}` | Apache 로그 전체 | 전체 액세스 로그 라인 |

**사용 예시**:

로그 형식: `192.168.1.1 GET /api/users 200`

```ruby
filter {
  grok {
    match => { "message" => "%{IP:client_ip} %{WORD:method} %{URIPATHPARAM:request} %{NUMBER:status}" }
  }
}
```

결과:
```json
{
  "client_ip": "192.168.1.1",
  "method": "GET",
  "request": "/api/users",
  "status": "200"
}
```

### 4.2 mutate — 필드 변환

```ruby
filter {
  mutate {
    # 필드 타입 변환
    convert => { "status" => "integer" }
    # 필드 이름 변경
    rename => { "client_ip" => "ip_address" }
    # 필드 삭제
    remove_field => ["host", "port"]
    # 필드 추가
    add_field => { "environment" => "production" }
    # 소문자 변환
    lowercase => ["method"]
  }
}
```

### 4.3 date — 날짜 파싱

```ruby
filter {
  date {
    match => ["timestamp", "ISO8601"]
    target => "@timestamp"
  }
}
```

- `match`: 파싱할 필드와 날짜 형식 지정
- `target`: 파싱 결과를 저장할 필드 (기본: `@timestamp`)

### 4.4 json — JSON 파싱

```ruby
filter {
  json {
    source => "message"
    target => "parsed_data"
  }
}
```

- `source`: JSON 문자열이 들어있는 필드
- `target`: 파싱 결과를 저장할 필드 (생략 시 루트에 병합)

### 4.5 dissect — 구분자 기반 파싱

```ruby
filter {
  dissect {
    mapping => {
      "message" => "%{client_ip} %{method} %{request} %{status}"
    }
  }
}
```

- grok보다 빠름 (정규식 사용하지 않음)
- 고정된 구분자 패턴의 로그에 적합
- grok은 유연하지만 CPU 비용이 높음

---

## 5. Output Plugin

### 주요 Output Plugin

| Plugin | 설명 | 용도 |
|---|---|---|
| `elasticsearch` | ES에 저장 | 로그 저장 및 검색 |
| `stdout` | 표준 출력 | 디버깅 |
| `file` | 파일로 저장 | 로그 백업 |
| `kafka` | Kafka로 전송 | 다른 시스템 연동 |

### 설정 예시

```ruby
output {
  # Elasticsearch 출력
  elasticsearch {
    hosts => ["http://elasticsearch:9200"]
    index => "app-logs-%{+YYYY.MM.dd}"
  }

  # 디버깅용 stdout
  stdout {
    codec => rubydebug
  }
}
```

---

## 6. Codec

| Codec | 설명 | 용도 |
|---|---|---|
| `json` | JSON 인코딩/디코딩 | JSON 형식 데이터 |
| `rubydebug` | 보기 좋은 출력 | 디버깅 (stdout과 함께) |
| `plain` | 단순 텍스트 | 일반 텍스트 로그 |
| `multiline` | 여러 줄 병합 | 스택 트레이스 등 |

```ruby
input {
  tcp {
    port => 5000
    codec => json    # 수신 데이터를 JSON으로 디코딩
  }
}

output {
  stdout {
    codec => rubydebug    # 보기 좋게 출력
  }
}
```

---

## 7. 전체 파이프라인 예시

```ruby
input {
  tcp {
    port => 5000
    codec => json
  }
}

filter {
  # 날짜 파싱
  date {
    match => ["timestamp", "ISO8601"]
    target => "@timestamp"
  }

  # 필드 변환
  mutate {
    remove_field => ["host", "port", "@version"]
    add_field => { "pipeline" => "tcp-json" }
  }
}

output {
  elasticsearch {
    hosts => ["http://elasticsearch:9200"]
    index => "app-logs-%{+YYYY.MM.dd}"
  }
  stdout {
    codec => rubydebug
  }
}
```

---

## 8. Docker Compose로 ELK Stack 구성

### docker-compose.yml

```yaml
services:
  elasticsearch:
    image: docker.elastic.co/elasticsearch/elasticsearch:8.13.0
    container_name: elasticsearch
    environment:
      - discovery.type=single-node
      - xpack.security.enabled=false
      - "ES_JAVA_OPTS=-Xms512m -Xmx512m"
    ports:
      - "9200:9200"
    volumes:
      - esdata:/usr/share/elasticsearch/data
    healthcheck:
      test: ["CMD-SHELL", "curl -sf http://localhost:9200/_cluster/health || exit 1"]
      interval: 10s
      timeout: 5s
      retries: 12

  logstash:
    image: docker.elastic.co/logstash/logstash:8.13.0
    container_name: logstash
    volumes:
      - ./logstash.conf:/usr/share/logstash/pipeline/logstash.conf
    ports:
      - "5000:5000"
      - "9600:9600"   # Logstash API
    environment:
      LS_JAVA_OPTS: "-Xms512m -Xmx512m"
    depends_on:
      elasticsearch:
        condition: service_healthy

  kibana:
    image: docker.elastic.co/kibana/kibana:8.13.0
    container_name: kibana
    ports:
      - "5601:5601"
    depends_on:
      elasticsearch:
        condition: service_healthy

volumes:
  esdata:
    driver: local
```

### logstash.conf

```ruby
input {
  tcp {
    port => 5000
    codec => json
  }
}

filter {
  date {
    match => ["timestamp", "ISO8601"]
    target => "@timestamp"
  }
  mutate {
    remove_field => ["host", "port", "@version"]
  }
}

output {
  elasticsearch {
    hosts => ["http://elasticsearch:9200"]
    index => "app-logs-%{+YYYY.MM.dd}"
  }
  stdout {
    codec => rubydebug
  }
}
```

### 실행 및 테스트

```bash
# ELK 스택 실행
docker compose up -d

# 상태 확인
docker compose ps

# Elasticsearch 확인
curl -X GET "http://localhost:9200/_cluster/health?pretty"

# 테스트 로그 전송 (TCP)
echo '{"timestamp":"2025-03-01T10:00:00Z","level":"INFO","message":"User logged in","user_id":"user_001"}' | nc localhost 5000

# Elasticsearch에서 확인
curl -X GET "http://localhost:9200/app-logs-*/_search?pretty"
```

---

## 9. 실습: TCP Input으로 다양한 로그 수집

```bash
# INFO 로그
echo '{"timestamp":"2025-03-01T10:00:00Z","level":"INFO","service":"auth","message":"User login successful","user_id":"user_001"}' | nc localhost 5000

# ERROR 로그
echo '{"timestamp":"2025-03-01T10:01:00Z","level":"ERROR","service":"payment","message":"Payment processing failed","error_code":"PAY_001"}' | nc localhost 5000

# WARN 로그
echo '{"timestamp":"2025-03-01T10:02:00Z","level":"WARN","service":"inventory","message":"Low stock alert","product_id":"PROD_123","remaining":5}' | nc localhost 5000
```

Kibana에서 확인:
1. http://localhost:5601 접속
2. **Stack Management** → **Data Views** → **Create data view**
3. Name: `app-logs-*`, Timestamp field: `@timestamp`
4. **Discover**에서 로그 확인

---

## 10. 실습: 다양한 Filter 적용 (Apache 로그 파싱)

### logstash-advanced.conf

```ruby
input {
  tcp {
    port => 5000
    codec => plain
  }
}

filter {
  # Apache 형식 로그 파싱
  grok {
    match => { "message" => "%{IP:client_ip} - - \[%{HTTPDATE:timestamp}\] \"%{WORD:method} %{URIPATHPARAM:request} HTTP/%{NUMBER:http_version}\" %{NUMBER:status} %{NUMBER:bytes}" }
  }

  # 날짜 파싱
  date {
    match => ["timestamp", "dd/MMM/yyyy:HH:mm:ss Z"]
    target => "@timestamp"
  }

  # 타입 변환
  mutate {
    convert => {
      "status" => "integer"
      "bytes" => "integer"
    }
    remove_field => ["host", "port", "@version", "timestamp"]
  }

  # 상태 코드별 분류
  if [status] >= 500 {
    mutate { add_field => { "severity" => "error" } }
  } else if [status] >= 400 {
    mutate { add_field => { "severity" => "warning" } }
  } else {
    mutate { add_field => { "severity" => "info" } }
  }
}

output {
  elasticsearch {
    hosts => ["http://elasticsearch:9200"]
    index => "access-logs-%{+YYYY.MM.dd}"
  }
  stdout {
    codec => rubydebug
  }
}
```

### 테스트 데이터 전송

```bash
echo '192.168.1.1 - - [01/Mar/2025:10:00:00 +0000] "GET /api/users HTTP/1.1" 200 1234' | nc localhost 5000
echo '192.168.1.2 - - [01/Mar/2025:10:01:00 +0000] "POST /api/orders HTTP/1.1" 500 567' | nc localhost 5000
echo '10.0.0.1 - - [01/Mar/2025:10:02:00 +0000] "GET /api/products/999 HTTP/1.1" 404 89' | nc localhost 5000
```

---

## 11. Logstash 성능 최적화

### 11.1 파이프라인 설정

| 설정 | 기본값 | 설명 |
|---|---|---|
| `pipeline.workers` | CPU 코어 수 | 필터/출력 처리 워커 수 |
| `pipeline.batch.size` | 125 | 한 번에 처리할 이벤트 수 |
| `pipeline.batch.delay` | 50 | 배치가 채워지길 기다리는 시간(ms) |

logstash.yml:
```yaml
pipeline.workers: 4
pipeline.batch.size: 250
pipeline.batch.delay: 50
```

- `pipeline.workers`: CPU 코어 수에 맞추되, I/O 바운드 작업이 많으면 더 높게
- `pipeline.batch.size`: 메모리가 충분하면 늘려서 처리량 향상
- `pipeline.batch.delay`: 지연 시간을 줄이면 실시간성 ↑, 처리량 ↓

### 11.2 Persistent Queue (영속 큐)

기본적으로 Logstash는 인메모리 큐를 사용하며, 장애 시 데이터 유실 가능.

```yaml
queue.type: persisted
queue.max_bytes: 1gb
queue.checkpoint.writes: 1024
```

| 설정 | 설명 |
|---|---|
| `queue.type` | `memory` (기본) 또는 `persisted` |
| `queue.max_bytes` | 큐 최대 크기 |
| `queue.checkpoint.writes` | 체크포인트 주기 |

- 장점: 장애 시 데이터 유실 방지, 출력 플러그인 장애 시 버퍼 역할
- 단점: 디스크 I/O 발생으로 성능 약간 감소

### 11.3 JVM 메모리 설정

jvm.options:
```
-Xms1g
-Xmx1g
```

- Heap 크기는 물리 메모리의 50% 이하로 설정
- Xms와 Xmx를 같은 값으로 설정 (GC 오버헤드 방지)
- 일반적으로 1g~4g 사이가 적절

### 11.4 불필요한 필터 제거

```ruby
# 비효율적: 모든 이벤트에 grok 적용
filter {
  grok { ... }
  mutate { remove_field => ["message"] }
}

# 효율적: 조건부 필터 적용
filter {
  if [type] == "apache" {
    grok { ... }
  }
}
```

---

## 12. 필터 처리 비용 순위

비용 낮음 → 높음:

```
dissect < mutate < date < json < csv < grok < geoip < ruby
```

| 필터 | 상대 비용 | 권장 사용 |
|---|---|---|
| `dissect` | 매우 낮음 | 고정 패턴 로그 파싱 시 grok 대신 사용 |
| `mutate` | 낮음 | 필드 변환 |
| `date` | 낮음 | 타임스탬프 파싱 |
| `json` | 중간 | JSON 파싱 |
| `csv` | 중간 | CSV 파싱 |
| `grok` | 높음 | 복잡한 비정형 로그만 사용 |
| `geoip` | 높음 | IP → 위치 변환 필요 시 |
| `ruby` | 매우 높음 | 최후의 수단 |

> 가능하면 dissect → grok 순서로 시도. grok은 정규식 비용이 높으므로 꼭 필요한 경우에만 사용.

---

## 13. Logstash 모니터링

### 모니터링 API 활성화

logstash.yml:
```yaml
api.http.host: "0.0.0.0"
api.http.port: 9600
```

### 주요 모니터링 엔드포인트

| 엔드포인트 | 설명 |
|---|---|
| `/_node/stats` | 전체 노드 통계 |
| `/_node/stats/pipelines` | 파이프라인별 통계 |
| `/_node/stats/jvm` | JVM 메모리, GC 통계 |
| `/_node/hot_threads` | CPU를 많이 사용하는 스레드 |

```bash
# 파이프라인 통계 확인
curl -s "http://localhost:9600/_node/stats/pipelines?pretty"
```

### Pipeline Stats 해석

```json
{
  "pipelines": {
    "main": {
      "events": {
        "in": 10000,
        "filtered": 10000,
        "out": 10000,
        "duration_in_millis": 5000,
        "queue_push_duration_in_millis": 100
      },
      "plugins": {
        "inputs": [...],
        "filters": [
          {
            "id": "grok_filter",
            "events": { "in": 10000, "out": 9500, "duration_in_millis": 3000 },
            "name": "grok"
          }
        ],
        "outputs": [...]
      }
    }
  }
}
```

핵심 지표:
- `events.in` vs `events.out`: 차이가 크면 필터에서 drop 또는 에러 발생
- `duration_in_millis`: 처리 시간 — 높으면 해당 플러그인이 병목
- 필터별 duration을 비교하여 가장 느린 필터 식별

### Queue 상태 확인

```bash
curl -s "http://localhost:9600/_node/stats/pipelines?pretty" | jq '.pipelines.main.queue'
```

```json
{
  "type": "persisted",
  "events_count": 0,
  "queue_size_in_bytes": 0,
  "max_queue_size_in_bytes": 1073741824
}
```

- `events_count`: 큐에 대기 중인 이벤트 수 — 높으면 출력이 못 따라가는 상황
- `queue_size_in_bytes`: 현재 큐 사용량
- `max_queue_size_in_bytes`: 큐 최대 크기

---

## 14. 트러블슈팅

### 이슈 1: Logstash가 시작되지 않음 — 설정 파일 오류

**증상**
```
[ERROR] Pipeline aborted due to error
```

**해결**
```bash
# 설정 파일 문법 검사
/usr/share/logstash/bin/logstash --config.test_and_exit \
  -f /usr/share/logstash/pipeline/logstash.conf
```

---

### 이슈 2: grok 패턴 매칭 실패 — `_grokparsefailure`

**증상**: `tags` 필드에 `_grokparsefailure` 추가됨

**해결**:
- Grok Debugger (Kibana Dev Tools 또는 grokdebugger.com)로 패턴 테스트
- `break_on_match => false`로 여러 패턴 시도
- 디버깅용 stdout 추가

```ruby
filter {
  grok {
    match => { "message" => [...] }
    tag_on_failure => ["_grok_failed"]
  }
}

output {
  if "_grok_failed" in [tags] {
    stdout { codec => rubydebug }
  }
}
```

---

### 이슈 3: Elasticsearch 연결 실패

**증상**
```
[ERROR] Attempted to send a bulk request but Elasticsearch appears to be unreachable
```

**해결**:
- Elasticsearch가 실행 중인지 확인
- 네트워크 연결 확인 (docker network)
- hosts 설정 확인

```bash
# Elasticsearch 상태 확인
curl -X GET "http://elasticsearch:9200/_cluster/health?pretty"

# Docker 네트워크 확인
docker network ls
docker network inspect <network_name>
```

---

### 이슈 4: 메모리 부족 (OutOfMemoryError)

**증상**: Logstash 프로세스 크래시, OOM 에러

**해결**:
```
# jvm.options
-Xms2g
-Xmx2g
```

- `pipeline.batch.size`를 줄여 메모리 사용량 감소
- 불필요한 필드를 일찍 제거 (`mutate remove_field`)

---
---

# Day 04 - E-commerce 기반 로그 설계 전략 실습

## 1. 로그 설계 개요

### 1.1 로그란 무엇인가

로그란 시스템 내에서 발생하는 **이벤트를 기록하는 데이터**이다.

E-commerce 환경에서 로그가 중요한 이유:
- **트랜잭션 추적**: 주문, 결제, 환불 등의 흐름 파악
- **사용자 행동 분석**: 제품 검색, 클릭, 장바구니 담기, 결제 완료 등의 사용자 행동 데이터 확보
- **장애 감지 및 디버깅**: 시스템 오류 및 장애 원인 분석

### 1.2 E-commerce 로그 유형

| 로그 유형 | 설명 | 예시 |
|---|---|---|
| Application Logs | 시스템 및 애플리케이션 실행 기록 | API 호출, 오류 로그 |
| Security Logs | 보안 관련 이벤트 기록 | 로그인 시도, 비정상적 접근 |
| Business Logs | 사용자 행동 및 비즈니스 관련 로그 | 장바구니 추가, 주문 완료, 페이지 방문 |

### 1.3 User Activity 로그 설계의 중요성

User Activity 로그는 사용자의 행동을 기록하여 비즈니스 인사이트를 도출하고, 보안 및 장애 대응을 위한 필수 데이터이다.

활용 사례:
- **E-commerce 분석**: 제품 클릭, 장바구니 추가, 결제 완료 등 사용자 행동 분석
- **마케팅 최적화**: 인기 상품, 이탈율 분석
- **보안 모니터링**: 비정상적인 로그인 시도, 이상한 트랜잭션 탐지

---

## 2. User Activity 로그 설계

### 2.1 로그 설계 원칙 — 기본 구성 요소

| 필드명 | 설명 | 예시 |
|---|---|---|
| `event_id` | 이벤트 식별자 (UUID) | 550e8400-e29b-41d4-a716-446655440000 |
| `timestamp` | 이벤트 발생 시간 (ISO 8601) | 2025-03-03T10:15:30Z |
| `user_id` | 사용자 식별자 | user_001 |
| `session_id` | 세션 식별자 | session_5678 |
| `event_type` | 이벤트 유형 | view_product, add_to_cart, purchase_complete |
| `device` | 사용자 장치 정보 | mobile, desktop |
| `location` | 사용자 위치 | Seoul, Korea |
| `page_url` | 이벤트 발생한 URL | /product/12345 |
| `product_info` | 제품 정보 | { "id": "12345", "name": "Wireless Mouse" } |

### 2.2 JSON 데이터 모델 예시

사용자가 제품을 장바구니에 추가한 경우:

```json
{
  "event_id": "a1b2c3d4-5678-9012-3456-abcdef123456",
  "timestamp": "2025-03-03T10:15:30Z",
  "user_id": "user_001",
  "session_id": "session_5678",
  "event_type": "add_to_cart",
  "device": "mobile",
  "location": "Seoul, Korea",
  "ip_address": "192.168.1.10",
  "user_agent": "Mozilla/5.0 (iPhone; CPU iPhone OS 15_0 like Mac OS X)",
  "page_url": "/product/12345",
  "product_info": {
    "id": "12345",
    "name": "Wireless Mouse",
    "category": "Electronics",
    "price": 35.99
  }
}
```

설계 핵심 포인트:
- ISO 8601 형식으로 timestamp 저장
- UUID 기반의 event_id 사용
- session_id를 통해 사용자 세션 추적
- event_type으로 사용자 행동 유형을 구분
- device, location, user_agent 등으로 사용 환경 파악

### 2.3 이벤트 유형 (event_type)

| 이벤트 유형 | 설명 |
|---|---|
| `view_product` | 제품 상세 페이지 조회 |
| `add_to_cart` | 장바구니에 상품 추가 |
| `remove_from_cart` | 장바구니에서 상품 제거 |
| `begin_checkout` | 결제 페이지 방문 |
| `purchase_complete` | 구매 완료 |
| `search` | 제품 검색 |
| `click_banner` | 배너 광고 클릭 |
| `view_category` | 특정 카테고리 페이지 방문 |
| `login_success` | 로그인 성공 |
| `logout` | 로그아웃 |
| `failed_login` | 로그인 실패 (보안 모니터링용) |

### 2.4 로그 수집 및 저장 설계

실시간 로그 수집 아키텍처:

```
[Frontend] → [Backend API] → [Kafka] → [Logstash] → [Elasticsearch] → [Kibana]
[Frontend] → [Backend API] → [Log File] → [Logstash] → [Elasticsearch] → [Kibana]
```

- **Frontend**: 사용자 이벤트를 감지하여 로그 전송
- **Backend API**: 로그를 Kafka 또는 파일로 전송
- **Kafka**: 대용량 로그 데이터 버퍼링 및 전달
- **Logstash**: 로그 데이터를 가공하여 Elasticsearch에 저장
- **Elasticsearch**: 로그 저장 및 검색
- **Kibana**: 로그 데이터 시각화 및 분석

---

## 3. Google Analytics 자동 수집 이벤트 참고

Google Analytics 4 (GA4)에서는 별도의 코드 추가 없이 자동으로 수집하는 이벤트를 제공한다. 로그 설계 시 참고할 수 있다.

### 웹사이트 & 앱 공통 이벤트

| 이벤트 이름 | 설명 | 트리거 조건 |
|---|---|---|
| `first_visit` | 사용자가 처음 방문할 때 | 첫 방문 시 |
| `session_start` | 활동을 시작할 때 | 세션 시작 시 |
| `user_engagement` | 일정 시간 동안 사용한 경우 | 일정 시간 경과 시 |

### 웹사이트(Web) 자동 수집 이벤트

| 이벤트 이름 | 설명 | 트리거 조건 |
|---|---|---|
| `page_view` | 새로운 페이지 방문 | URL 변경 시 (SPA 지원) |
| `click` | 링크 또는 요소 클릭 | 클릭 이벤트 발생 시 |
| `scroll` | 페이지 90% 이상 스크롤 | 스크롤 90% 도달 시 |
| `file_download` | 파일 다운로드 | PDF, ZIP 등 다운로드 시 |
| `view_search_results` | 사이트 내 검색 수행 | `?q=` 등 검색 URL 포함 시 |

### 모바일 앱(App) 자동 수집 이벤트

| 이벤트 이름 | 설명 | 트리거 조건 |
|---|---|---|
| `app_install` | 앱 설치 | 앱 설치 시 |
| `app_remove` | 앱 제거 | 앱 삭제 시 |
| `app_update` | 앱 업데이트 | 앱 업데이트 시 |
| `screen_view` | 특정 화면 방문 | 화면 이동 시 |
| `in_app_purchase` | 앱 내 구매 완료 | 결제 성공 시 |

### 데이터 활용 예시

- `page_view` → 사용자가 어떤 제품 페이지를 많이 조회했는지 분석
- `click` → 상품 상세 페이지로 이동한 버튼 클릭 수 측정
- `file_download` → 제품 설명서(PDF) 다운로드 횟수 추적
- `view_search_results` → 검색 쿼리를 기반으로 인기 키워드 분석
- `user_engagement` → 특정 페이지에서 머문 시간을 분석하여 콘텐츠 최적화

---

## 4. E-commerce 로그 설계 종합

### 4.1 완성된 데이터 모델

```json
{
  "event_id": "uuid-1234",
  "timestamp": "2025-03-03T10:15:30Z",
  "user_id": "user_001",
  "session_id": "session_5678",
  "event_type": "add_to_cart",
  "user_agent": "Mozilla/5.0",
  "ip_address": "192.168.1.10",
  "device": "mobile",
  "location": "Seoul, Korea",
  "page_url": "/product/12345",
  "product": {
    "id": "12345",
    "name": "Wireless Mouse",
    "category": "Electronics",
    "price": 35.99
  }
}
```

### 4.2 로그 설계 핵심 요소 정리

| 카테고리 | 필드 | 목적 |
|---|---|---|
| 식별자 | event_id, user_id, session_id | 이벤트/사용자/세션 추적 |
| 시간 정보 | timestamp | 이벤트 발생 시점 기록 |
| 사용자 행동 | event_type | 행동 유형 분류 및 분석 |
| 디바이스/위치 | user_agent, ip_address, device, location | 사용 환경 파악 |
| 비즈니스 데이터 | product (id, name, category, price) | 상품 관련 분석 |