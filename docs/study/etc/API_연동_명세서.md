# API 연동 명세서

> **Base URL** `http://localhost:8080`
> **Content-Type** `application/json` (GET 요청 제외)
> **최종 수정** 2026-05-30

---

## 공통 응답 구조

모든 API는 아래 래퍼 객체로 응답을 반환합니다.

```json
{
  "result": true,
  "message": {
    /* 실제 데이터 */
  }
}
```

### 성공 응답

| 필드        | 타입                        | 설명        |
|-----------|---------------------------|-----------|
| `result`  | `boolean`                 | 항상 `true` |
| `message` | `object \| array \| null` | 응답 데이터 본문 |

### 에러 응답

```json
{
  "result": false,
  "error": {
    "errorCode": "NOT_FOUND_PRODUCT",
    "errorMessage": "상품을 찾을 수 없습니다."
  }
}
```

| 필드                   | 타입        | 설명                |
|----------------------|-----------|-------------------|
| `result`             | `boolean` | 항상 `false`        |
| `error.errorCode`    | `string`  | 에러 식별 코드          |
| `error.errorMessage` | `string`  | 사람이 읽을 수 있는 에러 설명 |

### 공통 에러 코드표

| HTTP Status | errorCode                           | errorMessage                        | 발생 조건                  |
|-------------|-------------------------------------|-------------------------------------|------------------------|
| `400`       | `VALIDATE_ERROR`                    | 필드별 유효성 메시지                         | Request Body 유효성 검사 실패 |
| `200`       | `NOT_FOUND_PRODUCT`                 | 상품을 찾을 수 없습니다.                      | 존재하지 않는 상품 ID          |
| `200`       | `NOT_FOUND_USER`                    | 유저를 찾을 수 없습니다.                      | 존재하지 않는 유저 ID          |
| `200`       | `NOT_FOUND_ORDER`                   | 주문 내역을 확인 할 수 없습니다.                 | 존재하지 않는 주문 ID          |
| `200`       | `NOT_FOUND_CATEGORY`                | 카테고리를 찾을 수 없습니다.                    | 존재하지 않는 카테고리 ID        |
| `200`       | `INSUFFICIENT_STOCK`                | 상품의 재고가 부족합니다.                      | 주문 수량 > 재고             |
| `200`       | `INVALID_PRODUCT_STATUS_TRANSITION` | 판매 중 상태로 변경하려면 재고가 최소 1개 이상이어야 합니다. | 재고 0인 상품을 SALE로 전환 시도  |
| `500`       | `SERVER_ERROR`                      | 서버 내부 오류 메시지                        | 예상치 못한 서버 오류           |

> **참고** `ServiceException`은 HTTP 200으로 래핑되어 반환됩니다. 에러 판별은 `result` 필드로 구분하세요.

---

## 공통 Enum 타입

### OrderStatus

| 값           | 설명            |
|-------------|---------------|
| `PENDING`   | 주문 완료 (결제 대기) |
| `COMPLETED` | 처리 완료         |
| `CANCELED`  | 취소됨           |

### ProductStatus

| 값              | 설명         |
|----------------|------------|
| `SALE`         | 판매 중       |
| `SOLD_OUT`     | 품절         |
| `HIDDEN`       | 가공 중 (비노출) |
| `DISCONTINUED` | 판매 종료      |

---

## 1. Product API

**Base Path:** `/api/products`

---

### 1-1. 상품 전체 목록 조회

```
GET /api/products
```

페이지네이션 없이 전체 상품 목록을 반환합니다. 상품 수가 많을 경우 `/api/products/search` 사용을 권장합니다.

**요청 파라미터:** 없음

**응답 예시 `200 OK`**

```json
{
  "result": true,
  "message": [
    {
      "id": 1,
      "categoryId": 2,
      "name": "스파르타 후드티",
      "description": "편안한 착용감의 후드티",
      "price": 39000.00,
      "stock": 150,
      "productCode": "PROD-2026-A1B2C3D4-...",
      "status": "SALE",
      "createdAt": "2026-05-01 10:00:00"
    }
  ]
}
```

**Response 필드**

| 필드            | 타입               | 설명                            |
|---------------|------------------|-------------------------------|
| `id`          | `number`         | 상품 ID                         |
| `categoryId`  | `number`         | 카테고리 ID                       |
| `name`        | `string`         | 상품명                           |
| `description` | `string \| null` | 상품 설명                         |
| `price`       | `number`         | 판매가                           |
| `stock`       | `number`         | 재고 수량                         |
| `productCode` | `string`         | 상품 고유 코드 (`PROD-2026-{UUID}`) |
| `status`      | `ProductStatus`  | 상품 상태                         |
| `createdAt`   | `string`         | 등록일시 (`yyyy-MM-dd HH:mm:ss`)  |

---

### 1-2. 상품 동적 검색 (페이지네이션)

```
GET /api/products/search
```

상품명, 상태, 가격 범위로 동적 필터링하며 페이지 단위로 반환합니다.

**Query Parameters**

| 파라미터       | 타입              | 필수 | 설명                       | 예시          |
|------------|-----------------|----|--------------------------|-------------|
| `name`     | `string`        | 선택 | 상품명 부분 일치 검색             | `스파르타`      |
| `status`   | `ProductStatus` | 선택 | 상품 상태 필터                 | `SALE`      |
| `minPrice` | `number`        | 선택 | 최소 가격 (이상)               | `10000`     |
| `maxPrice` | `number`        | 선택 | 최대 가격 (이하)               | `50000`     |
| `page`     | `number`        | 선택 | 페이지 번호 (0부터 시작, 기본값 `0`) | `0`         |
| `size`     | `number`        | 선택 | 페이지 크기 (기본값 `20`)        | `10`        |
| `sort`     | `string`        | 선택 | 정렬 기준 (`필드명,asc\|desc`)  | `price,asc` |

**요청 예시**

```
GET /api/products/search?name=후드&status=SALE&minPrice=10000&maxPrice=50000&page=0&size=10
```

**응답 예시 `200 OK`**

```json
{
  "result": true,
  "message": {
    "content": [
      {
        "id": 1,
        "categoryId": 2,
        "name": "스파르타 후드티",
        "description": "편안한 착용감의 후드티",
        "price": 39000.00,
        "stock": 150,
        "productCode": "PROD-2026-A1B2C3D4-...",
        "status": "SALE",
        "createdAt": "2026-05-01 10:00:00"
      }
    ],
    "pageable": {
      "pageNumber": 0,
      "pageSize": 10
    },
    "totalElements": 42,
    "totalPages": 5,
    "last": false,
    "first": true
  }
}
```

---

### 1-3. 카테고리별 판매 상품 목록 조회 (캐시 적용)

```
GET /api/products/category/{categoryId}
```

해당 카테고리에 속하고 상태가 `SALE`인 상품만 반환합니다.
응답은 Redis에 **10분간 캐싱**됩니다. 상품 등록/수정/상태변경 시 캐시가 자동으로 초기화됩니다.

**Path Parameters**

| 파라미터         | 타입       | 필수 | 설명          |
|--------------|----------|----|-------------|
| `categoryId` | `number` | 필수 | 조회할 카테고리 ID |

**요청 예시**

```
GET /api/products/category/2
```

**응답 예시 `200 OK`**

```json
{
  "result": true,
  "message": [
    {
      "id": 1,
      "categoryId": 2,
      "name": "스파르타 후드티",
      "description": "편안한 착용감의 후드티",
      "price": 39000.00,
      "stock": 150,
      "productCode": "PROD-2026-A1B2C3D4-...",
      "status": "SALE",
      "createdAt": "2026-05-01 10:00:00"
    }
  ]
}
```

**에러 응답**

| 조건              | errorCode            | HTTP Status |
|-----------------|----------------------|-------------|
| 존재하지 않는 카테고리 ID | `NOT_FOUND_CATEGORY` | `200`       |

---

### 1-4. 상품 단건 조회

```
GET /api/products/{id}
```

**Path Parameters**

| 파라미터 | 타입       | 필수 | 설명        |
|------|----------|----|-----------|
| `id` | `number` | 필수 | 조회할 상품 ID |

**요청 예시**

```
GET /api/products/1
```

**응답 예시 `200 OK`**

```json
{
  "result": true,
  "message": {
    "id": 1,
    "categoryId": 2,
    "name": "스파르타 후드티",
    "description": "편안한 착용감의 후드티",
    "price": 39000.00,
    "stock": 150,
    "productCode": "PROD-2026-A1B2C3D4-...",
    "status": "SALE",
    "createdAt": "2026-05-01 10:00:00"
  }
}
```

**에러 응답**

| 조건            | errorCode           | HTTP Status |
|---------------|---------------------|-------------|
| 존재하지 않는 상품 ID | `NOT_FOUND_PRODUCT` | `200`       |

---

### 1-5. 상품 등록

```
POST /api/products
Content-Type: application/json
```

**Request Body**

| 필드            | 타입       | 필수 | 유효성               | 설명              |
|---------------|----------|----|-------------------|-----------------|
| `categoryId`  | `number` | 필수 | `@NotNull`        | 카테고리 ID         |
| `name`        | `string` | 필수 | `@NotBlank`       | 상품명             |
| `description` | `string` | 선택 | —                 | 상품 설명           |
| `price`       | `number` | 필수 | `@Positive`       | 판매가 (0 초과)      |
| `stock`       | `number` | 필수 | `@PositiveOrZero` | 초기 재고 수량 (0 이상) |

**요청 예시**

```json
{
  "categoryId": 2,
  "name": "스파르타 후드티",
  "description": "편안한 착용감의 후드티",
  "price": 39000,
  "stock": 150
}
```

**응답 `201 Created`**

- `Location` 헤더로 생성된 리소스 URI 반환 → `/api/products/{id}`

```json
{
  "result": true,
  "message": {
    "id": 1,
    "categoryId": 2,
    "name": "스파르타 후드티",
    "description": "편안한 착용감의 후드티",
    "price": 39000.00,
    "stock": 150,
    "productCode": "PROD-2026-A1B2C3D4-E5F6G7H8-...",
    "status": "HIDDEN",
    "createdAt": "2026-05-30 14:00:00"
  }
}
```

> 신규 등록 상품의 초기 상태는 **`HIDDEN`** 입니다. 판매 시작 전 반드시 `PATCH /status`로 상태를 변경하세요.

**에러 응답**

| 조건              | errorCode            | HTTP Status |
|-----------------|----------------------|-------------|
| 유효성 검사 실패       | `VALIDATE_ERROR`     | `400`       |
| 존재하지 않는 카테고리 ID | `NOT_FOUND_CATEGORY` | `200`       |

---

### 1-6. 상품 전체 수정

```
PUT /api/products/{id}
Content-Type: application/json
```

상품의 모든 수정 가능 필드를 교체합니다. 일부 필드만 변경할 경우에도 전체 필드를 전송해야 합니다.

**Path Parameters**

| 파라미터 | 타입       | 필수 | 설명        |
|------|----------|----|-----------|
| `id` | `number` | 필수 | 수정할 상품 ID |

**Request Body**

| 필드            | 타입       | 필수 | 유효성               | 설명           |
|---------------|----------|----|-------------------|--------------|
| `categoryId`  | `number` | 필수 | `@NotNull`        | 카테고리 ID      |
| `name`        | `string` | 필수 | `@NotBlank`       | 상품명          |
| `description` | `string` | 선택 | —                 | 상품 설명        |
| `price`       | `number` | 필수 | `@Positive`       | 판매가 (0 초과)   |
| `stock`       | `number` | 필수 | `@PositiveOrZero` | 재고 수량 (0 이상) |

**요청 예시**

```json
{
  "categoryId": 2,
  "name": "스파르타 후드티 (리뉴얼)",
  "description": "2026 신형 후드티",
  "price": 42000,
  "stock": 200
}
```

**응답 `200 OK`**

```json
{
  "result": true,
  "message": {
    "id": 1,
    "categoryId": 2,
    "name": "스파르타 후드티 (리뉴얼)",
    "description": "2026 신형 후드티",
    "price": 42000.00,
    "stock": 200,
    "productCode": "PROD-2026-A1B2C3D4-...",
    "status": "SALE",
    "createdAt": "2026-05-01 10:00:00"
  }
}
```

**에러 응답**

| 조건              | errorCode            | HTTP Status |
|-----------------|----------------------|-------------|
| 유효성 검사 실패       | `VALIDATE_ERROR`     | `400`       |
| 존재하지 않는 상품 ID   | `NOT_FOUND_PRODUCT`  | `200`       |
| 존재하지 않는 카테고리 ID | `NOT_FOUND_CATEGORY` | `200`       |

---

### 1-7. 상품 상태 변경

```
PATCH /api/products/{id}/status
Content-Type: application/json
```

상품의 판매 상태만 부분 변경합니다.

**Path Parameters**

| 파라미터 | 타입       | 필수 | 설명        |
|------|----------|----|-----------|
| `id` | `number` | 필수 | 수정할 상품 ID |

**Request Body**

| 필드       | 타입              | 필수 | 유효성        | 설명      |
|----------|-----------------|----|------------|---------|
| `status` | `ProductStatus` | 필수 | `@NotNull` | 변경할 상태값 |

**요청 예시**

```json
{
  "status": "SALE"
}
```

**응답 `200 OK`**

```json
{
  "result": true,
  "message": {
    "id": 1,
    "categoryId": 2,
    "name": "스파르타 후드티",
    "description": "편안한 착용감의 후드티",
    "price": 39000.00,
    "stock": 150,
    "productCode": "PROD-2026-A1B2C3D4-...",
    "status": "SALE",
    "createdAt": "2026-05-01 10:00:00"
  }
}
```

**에러 응답**

| 조건                               | errorCode                           | HTTP Status |
|----------------------------------|-------------------------------------|-------------|
| 유효성 검사 실패 (`status` 누락 또는 잘못된 값) | `VALIDATE_ERROR`                    | `400`       |
| 존재하지 않는 상품 ID                    | `NOT_FOUND_PRODUCT`                 | `200`       |
| 재고 0인 상품을 `SALE`로 전환 시도          | `INVALID_PRODUCT_STATUS_TRANSITION` | `200`       |

---

## 2. Order API

**Base Path:** `/api/orders`

---

### 2-1. 주문 목록 조회 (Slice 페이지네이션)

```
GET /api/orders
```

조건 필터링 + 커서 방식 페이지네이션(Slice)으로 주문 목록을 반환합니다.
`Page`와 달리 전체 건수(`totalElements`)를 제공하지 않으며, `hasNext`로 다음 페이지 존재 여부만 확인할 수 있습니다.

**Query Parameters**

| 파라미터        | 타입            | 필수 | 설명                           | 예시              |
|-------------|---------------|----|------------------------------|-----------------|
| `status`    | `OrderStatus` | 선택 | 주문 상태 필터                     | `PENDING`       |
| `startDate` | `string`      | 선택 | 조회 시작일 (`yyyy-MM-dd`)        | `2026-05-01`    |
| `endDate`   | `string`      | 선택 | 조회 종료일 (`yyyy-MM-dd`)        | `2026-05-31`    |
| `page`      | `number`      | 선택 | 페이지 번호 (0부터 시작, 기본값 `0`)     | `0`             |
| `size`      | `number`      | 선택 | 페이지 크기 (기본값 `10`)            | `10`            |
| `sort`      | `string`      | 선택 | 정렬 기준 (기본값 `createdAt,desc`) | `createdAt,asc` |

**요청 예시**

```
GET /api/orders?status=PENDING&startDate=2026-05-01&endDate=2026-05-31&page=0&size=10
```

**응답 예시 `200 OK`**

```json
{
  "result": true,
  "message": {
    "content": [
      {
        "id": 42,
        "userId": 7,
        "totalPrice": 78000.00,
        "status": "PENDING",
        "items": [
          {
            "productId": 1,
            "productName": "스파르타 후드티",
            "quantity": 2,
            "price": 39000.00,
            "totalPrice": 78000.00
          }
        ],
        "createdAt": "2026-05-30 14:23:00"
      }
    ],
    "pageable": {
      "pageNumber": 0,
      "pageSize": 10,
      "sort": {
        "sorted": true,
        "direction": "DESC",
        "property": "createdAt"
      }
    },
    "numberOfElements": 1,
    "hasNext": false,
    "hasPrevious": false,
    "first": true,
    "last": true
  }
}
```

**Response 필드 — `content[]`**

| 필드                    | 타입            | 설명                            |
|-----------------------|---------------|-------------------------------|
| `id`                  | `number`      | 주문 ID                         |
| `userId`              | `number`      | 주문한 유저 ID                     |
| `totalPrice`          | `number`      | 주문 총액                         |
| `status`              | `OrderStatus` | 주문 상태                         |
| `items`               | `array`       | 주문 상품 목록                      |
| `items[].productId`   | `number`      | 상품 ID                         |
| `items[].productName` | `string`      | 상품명                           |
| `items[].quantity`    | `number`      | 주문 수량                         |
| `items[].price`       | `number`      | 상품 단가 (주문 시점 기준)              |
| `items[].totalPrice`  | `number`      | 해당 상품 소계 (`price × quantity`) |
| `createdAt`           | `string`      | 주문 일시 (`yyyy-MM-dd HH:mm:ss`) |

---

### 2-2. 주문 생성

```
POST /api/orders
Content-Type: application/json
```

**Request Body**

| 필드                     | 타입       | 필수 | 유효성        | 설명               |
|------------------------|----------|----|------------|------------------|
| `userId`               | `number` | 필수 | `@NotNull` | 주문하는 유저 ID       |
| `products`             | `array`  | 필수 | `@NotNull` | 주문 상품 목록 (1개 이상) |
| `products[].productId` | `number` | 필수 | —          | 상품 ID            |
| `products[].quantity`  | `number` | 필수 | —          | 주문 수량            |

**요청 예시**

```json
{
  "userId": 7,
  "products": [
    {
      "productId": 1,
      "quantity": 2
    },
    {
      "productId": 3,
      "quantity": 1
    }
  ]
}
```

**응답 `201 Created`**

- `Location` 헤더로 생성된 리소스 URI 반환 → `/api/orders/{id}`

```json
{
  "result": true,
  "message": {
    "id": 42,
    "userId": 7,
    "totalPrice": 117000.00,
    "status": "PENDING",
    "items": [
      {
        "productId": 1,
        "productName": "스파르타 후드티",
        "quantity": 2,
        "price": 39000.00,
        "totalPrice": 78000.00
      },
      {
        "productId": 3,
        "productName": "스파르타 머그컵",
        "quantity": 1,
        "price": 39000.00,
        "totalPrice": 39000.00
      }
    ],
    "createdAt": "2026-05-30 14:23:00"
  }
}
```

**에러 응답**

| 조건                                    | errorCode            | HTTP Status |
|---------------------------------------|----------------------|-------------|
| 유효성 검사 실패 (`userId` 또는 `products` 누락) | `VALIDATE_ERROR`     | `400`       |
| 존재하지 않는 유저 ID                         | `NOT_FOUND_USER`     | `200`       |
| 존재하지 않는 상품 ID                         | `NOT_FOUND_PRODUCT`  | `200`       |
| 주문 수량 > 재고 수량                         | `INSUFFICIENT_STOCK` | `200`       |

---

### 2-3. 주문 단건 조회

```
GET /api/orders/{id}
```

**Path Parameters**

| 파라미터 | 타입       | 필수 | 설명        |
|------|----------|----|-----------|
| `id` | `number` | 필수 | 조회할 주문 ID |

**요청 예시**

```
GET /api/orders/42
```

**응답 예시 `200 OK`**

```json
{
  "result": true,
  "message": {
    "id": 42,
    "userId": 7,
    "totalPrice": 78000.00,
    "status": "PENDING",
    "items": [
      {
        "productId": 1,
        "productName": "스파르타 후드티",
        "quantity": 2,
        "price": 39000.00,
        "totalPrice": 78000.00
      }
    ],
    "createdAt": "2026-05-30 14:23:00"
  }
}
```

**에러 응답**

| 조건            | errorCode         | HTTP Status |
|---------------|-------------------|-------------|
| 존재하지 않는 주문 ID | `NOT_FOUND_ORDER` | `200`       |

---

## 3. 프론트엔드 연동 시 주의사항

### 에러 판별 방법

서버가 `200 OK`를 반환하더라도 비즈니스 에러일 수 있습니다. 반드시 `result` 필드로 성공/실패를 구분하세요.

```javascript
// ❌ HTTP Status만으로 판별하면 안 됩니다.
// ✅ result 필드로 판별하세요.
const data = await response.json();
if (!data.result) {
  const {errorCode, errorMessage} = data.error;
  // errorCode별 분기 처리
}
```

### 주문 생성 후 Location 헤더 활용

```javascript
const response = await fetch('/api/orders', {method: 'POST', body: ...});
const location = response.headers.get('Location'); // "/api/orders/42"
// 상세 페이지 이동 또는 단건 조회에 바로 활용 가능
```

### 주문 목록 — Slice vs Page

`GET /api/orders`는 `Page`가 아닌 `Slice`를 반환합니다.

| 항목        | Slice (주문 목록) | Page (상품 검색)    |
|-----------|---------------|-----------------|
| 전체 건수     | 제공 안 함        | `totalElements` |
| 전체 페이지 수  | 제공 안 함        | `totalPages`    |
| 다음 페이지 유무 | `hasNext`     | `last`          |
| 적합한 UI 패턴 | 무한 스크롤 / 더 보기 | 페이지 번호 네비게이션    |

### 날짜 형식

- **요청** (Query Parameter): `yyyy-MM-dd` — 예: `2026-05-30`
- **응답** (JSON): `yyyy-MM-dd HH:mm:ss` — 예: `2026-05-30 14:23:00`

### 상품 상태 흐름

```
HIDDEN (기본값) → SALE → SOLD_OUT
                       → DISCONTINUED
                ← (재고 충전 후) SOLD_OUT → SALE
```

재고가 `0`인 상태에서 `SALE`로 직접 전환 시도하면 `INVALID_PRODUCT_STATUS_TRANSITION` 에러가 반환됩니다.

---

*이 문서는 소스코드 기반으로 자동 생성되었습니다. API 변경 시 함께 업데이트해 주세요.*
