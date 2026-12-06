# API 문서

> 이 파일을 복사해 `docs/api_spec.md` 로 저장한 뒤 채워 나갑니다.
> 설계 단계에서 먼저 작성하고, 구현하면서 바뀐 내용은 그 주의 PR 에 함께 반영합니다.
> Swagger(springdoc-openapi) 문서와 내용이 어긋나지 않게 관리합니다.

---

## 1. 공통 사항

| 항목 | 내용 |
|---|---|
| Base URL | `http://localhost:8080` <!-- Gateway 를 쓴다면 Gateway 주소 --> |
| 인증 방식 | <!-- JWT (Authorization: Bearer {accessToken}) / 세션 (JSESSIONID 쿠키) --> |
| Content-Type | `application/json` |
| 날짜 형식 | `yyyy-MM-dd HH:mm:ss` |
| 페이지 요청 | <!-- 오프셋: page(0부터), size / 커서: cursor, size --> |
| Swagger | `http://localhost:8080/swagger-ui.html` |

### 공통 응답 형식

```json
// 성공
{
  "data": { }
}

// 실패
{
  "error": {
    "errorCode": "NOT_FOUND_PRODUCT",
    "errorMessage": "상품을 찾을 수 없습니다."
  }
}
```

### 페이지 응답 형식

```json
{
  "data": {
    "content": [ ],
    "pageNumber": 0,
    "pageSize": 20,
    "totalElements": 135,
    "totalPages": 7,
    "isFirst": true,
    "isLast": false
  }
}
```

### 에러 코드

| HTTP 상태 | errorCode | 발생 상황 | 관련 요구사항 |
|:---:|---|---|---|
| 400 | `VALIDATION_ERROR` | 입력값 검증 실패 | 공통 |
| 401 | `UNAUTHORIZED` | 인증 정보 없음 또는 만료 | 공통 |
| 403 | `FORBIDDEN` | 권한 없음 (예: 일반 회원이 관리자 API 호출) | 공통 |
| <!-- 404 --> | <!-- NOT_FOUND_PRODUCT --> | <!-- 없는 상품 조회 --> | <!-- PRD-02 --> |
| <!-- 409 --> | <!-- DUPLICATE_EMAIL --> | <!-- 이미 가입된 이메일 --> | <!-- USR-01 --> |

---

## 2. API 목록

| 도메인 | 요구사항 ID | 기능 | Method | URL | 인증 | 권한 | 상태 |
|---|---|---|:---:|---|:---:|:---:|:---:|
| <!-- 회원 --> | <!-- USR-01 --> | <!-- 회원가입 --> | <!-- POST --> | <!-- /api/users --> | <!-- X --> | <!-- - --> | <!-- 설계 --> |
| <!-- 회원 --> | <!-- USR-02 --> | <!-- 로그인 --> | <!-- POST --> | <!-- /api/auth/login --> | <!-- X --> | <!-- - --> | <!-- 설계 --> |
| <!-- 상품 --> | <!-- PRD-01 --> | <!-- 상품 등록 --> | <!-- POST --> | <!-- /api/admin/products --> | <!-- O --> | <!-- ADMIN --> | <!-- 설계 --> |
| <!-- 주문 --> | <!-- ORD-01 --> | <!-- 주문 생성 --> | <!-- POST --> | <!-- /api/orders --> | <!-- O --> | <!-- USER --> | <!-- 설계 --> |

<!-- 상태 : 설계 / 구현 중 / 완료 -->

---

## 3. API 상세

API 마다 아래 양식을 복사해 작성합니다. 도메인별로 `###` 제목을 묶어 두면 찾기 쉽습니다.

### [요구사항 ID] 기능 이름

`METHOD /api/...`

- **설명** :
- **인증 / 권한** :
- **관련 수용 기준** :

**Path / Query Parameter**

| 이름 | 위치 | 타입 | 필수 | 설명 |
|---|:---:|---|:---:|---|
| | | | | |

**Request Body**

| 필드 | 타입 | 필수 | 제약 조건 | 설명 |
|---|---|:---:|---|---|
| | | | | |

```json
{
}
```

**Response** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| | | |

```json
{
  "data": {
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| | | |

---

<details>
<summary><b>작성 예시 : [ORD-01] 주문 생성</b></summary>

### [ORD-01] 주문 생성

`POST /api/orders`

- **설명** : 장바구니 또는 바로 구매로 선택한 상품을 주문합니다. 재고 차감, 쿠폰 사용, 포인트 차감이 모두 성공해야 주문이 확정되고, 하나라도 실패하면 앞 단계를 되돌립니다.
- **인증 / 권한** : 로그인 필요 / USER
- **관련 수용 기준** : 재고, 쿠폰, 포인트 검증 후 주문 확정 (ORD-01), 같은 주문 요청 키로 두 번 요청해도 주문 1건 (ORD-04)

**Request Header**

| 이름 | 필수 | 설명 |
|---|:---:|---|
| `Authorization` | O | `Bearer {accessToken}` |
| `Idempotency-Key` | O | 주문서 화면에서 발급한 주문 요청 키 |

**Request Body**

| 필드 | 타입 | 필수 | 제약 조건 | 설명 |
|---|---|:---:|---|---|
| `items` | Array | O | 1개 이상 | 주문 상품 목록 |
| `items[].skuId` | Long | O | | 옵션 조합(SKU) ID |
| `items[].quantity` | Integer | O | 1 이상 | 주문 수량 |
| `userCouponId` | Long | X | | 사용할 쿠폰 (주문당 1장) |
| `usePoint` | Long | O | 0 이상 | 사용할 포인트 |
| `addressId` | Long | O | | 배송지 ID |

```json
{
  "items": [
    { "skuId": 101, "quantity": 1 },
    { "skuId": 205, "quantity": 2 }
  ],
  "userCouponId": 31,
  "usePoint": 38165,
  "addressId": 7
}
```

**Response** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| `orderId` | Long | 주문 ID |
| `status` | String | 주문 상태 (`payment_completed`) |
| `totalAmount` | Long | 상품 금액 합계 |
| `discountAmount` | Long | 할인 금액 |
| `paidPoint` | Long | 결제한 포인트 |
| `orderedAt` | String | 주문 일시 |

```json
{
  "data": {
    "orderId": 1024,
    "status": "payment_completed",
    "totalAmount": 44900,
    "discountAmount": 6735,
    "paidPoint": 38165,
    "orderedAt": "2026-12-10 14:02:11"
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 400 | `VALIDATION_ERROR` | 수량이 0 이하이거나 상품이 비어 있음 |
| 400 | `COUPON_NOT_APPLICABLE` | 최소 주문 금액 미달, 적용 대상 아님, 만료된 쿠폰 |
| 409 | `OUT_OF_STOCK` | 재고 부족 |
| 409 | `INSUFFICIENT_POINT` | 보유 포인트 부족 |
| 409 | `DUPLICATE_ORDER_REQUEST` | 이미 처리된 주문 요청 키 |

</details>
