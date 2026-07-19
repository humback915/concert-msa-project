# 18. ElasticSearch 집계, Kibana 대시보드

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
