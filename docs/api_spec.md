# API 문서

> 이 파일을 복사해 `docs/api_spec.md` 로 저장한 뒤 채워 나갑니다.
> 설계 단계에서 먼저 작성하고, 구현하면서 바뀐 내용은 그 주의 PR 에 함께 반영합니다.
> Swagger(springdoc-openapi) 문서와 내용이 어긋나지 않게 관리합니다.

---

## 1. 공통 사항

| 항목 | 내용                                        |
|---|-------------------------------------------|
| Base URL | `http://localhost:8083`                   |
| 인증 방식 | JWT (Authorization: Bearer {accessToken}) |
| Content-Type | `application/json`                        |
| 날짜 형식 | `yyyy-MM-dd HH:mm:ss`                     |
| 페이지 요청 | 오프셋: page (0부터), size (기본 20 또는 10)       |
| Swagger | `http://localhost:8083/swagger-ui.html`   |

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
| 400 | VALIDATION_ERROR | 입력값 검증 실패 | 공통 |
| 400 | CANNOT_CHANGE_OWN_ROLE | 관리자가 자기 자신의 권한 변경 시도 | USR-03 |
| 400 | INVALID_PRODUCT_OPTION | 옵션 JSON 형식 위반 | PRD-01 |
| 401 | UNAUTHORIZED | 인증 정보 없음 또는 만료 | 공통 |
| 401 | EXPIRED_TOKEN | Access Token 만료 | USR-02 |
| 401 | INVALID_TOKEN | 위조 · 형식 오류 토큰 | USR-02 |
| 401 | INVALID_REFRESH_TOKEN | 만료 · 폐기 · 저장되지 않은 Refresh Token | USR-02 |
| 401 | LOGIN_FAILED | 이메일 또는 비밀번호 불일치 | USR-02 |
| 403 | FORBIDDEN | 권한 없음 (일반 회원이 관리자 API 호출) | USR-03 |
| 404 | NOT_FOUND_USER | 없는 회원 | USR-03 |
| 404 | NOT_FOUND | 존재하지 않는 URL | 공통 |
| 404 | NOT_FOUND_POINT_CHARGE | 없는 충전 신청 | PNT-01 |
| 405 | METHOD_NOT_ALLOWED | 지원하지 않는 HTTP 메서드 | 공통 |
| 409 | DUPLICATE_EMAIL | 이미 가입된 이메일 | USR-01 |
| 423 | ACCOUNT_LOCKED | 로그인 5회 연속 실패로 10분 잠금 | USR-02 |
| 404 | NOT_FOUND_PRODUCT | 없는 상품 | PRD-02 |
| 409 | OUT_OF_STOCK | 재고 부족 | ORD-01, ORD-03 |
| 400 | COUPON_NOT_APPLICABLE | 최소 주문 금액 미달, 적용 대상 아님, 만료된 쿠폰 | ORD-01 |
| 409 | INSUFFICIENT_POINT | 보유 포인트 부족 | PNT-02 |
| 409 | CANCEL_NOT_ALLOWED | 배송 준비 이후 상태에서 취소 신청 | RFD-01 |
| 409 | ALREADY_PROCESSED_CHARGE | 이미 승인된 충전 신청을 다시 승인 | PNT-01 |
| 500 | INTERNAL_SERVER_ERROR | 서버 내부 오류 (상세 내용은 응답에 노출하지 않음) | 공통 |


---

## 2. API 목록

| 도메인 | 요구사항 ID | 기능 | Method | URL | 인증 | 권한 | 상태 |
|---|---|---|:---:|---|:---:|:---:|:--:|
| 회원 | USR-01 | 이메일 중복 확인 | GET | /api/users/check-email | X | - | 완료 |
| 회원 | USR-01 | 회원가입 | POST | /api/users | X | - | 완료 |
| 회원 | USR-02 | 로그인 | POST | /api/auth/login | X | - | 완료 |
| 회원 | USR-02 | 토큰 재발급 | POST | /api/auth/reissue | X | - | 완료 |
| 회원 | USR-03 | 관리자 권한 부여 | PATCH | /api/admin/users/{userId}/role | O | ADMIN | 완료 |
| 회원 | PRD-01 | 상품 등록 | POST | /api/admin/products | O | ADMIN | 완료 |
| 상품 | PRD-01 | 상품 수정 | PUT | /api/admin/products/{productId} | O | ADMIN |   |
| 상품 | PRD-02 | 상품 목록 조회 | GET | /api/products | X | - | 완료 |
| 상품 | PRD-02 | 상품 상세 조회 | GET | /api/products/{productId} | X | - | 완료 |
| 포인트 | PNT-01 | 포인트 충전 신청 | POST | /api/points/charges | O | USER | 완료 |
| 포인트 | PNT-01 | 포인트 충전 승인 | PATCH | /api/admin/points/charges/{chargeId}/approve | O | ADMIN | 완료 |
| 포인트 | PNT-03 | 내 포인트 잔액 · 원장 조회 | GET | /api/points/me | O | USER | 완료 |
| 쿠폰 | CPN-01 | 쿠폰 정책 생성 | POST | /api/admin/coupons | O | ADMIN | 설계 |
| 쿠폰 | CPN-02 | 쿠폰 발급 | POST | /api/coupons/{couponId}/issue | O | USER | 설계 |
| 쿠폰 | CPN-02 | 내 쿠폰 조회 | GET | /api/users/me/coupons | O | USER | 설계 |
| 주문 | ORD-01 | 주문 생성 | POST | /api/orders | O | USER | 설계 |
| 주문 | ORD-05 | 내 주문 목록 조회 | GET | /api/orders | O | USER | 설계 |
| 주문 | ORD-05 | 주문 상세 조회 | GET | /api/orders/{orderId} | O | USER | 설계 |
| 취소 | RFD-01 | 주문 취소 신청 | POST | /api/orders/{orderId}/cancel | O | USER | 설계 |
| 취소 | RFD-01, RFD-04 | 주문 취소 승인 | PATCH | /api/admin/orders/{orderId}/cancel/approve | O | ADMIN | 설계 |
<!-- 상태 : 설계 / 구현 중 / 완료 -->

---

## 3. API 상세

API 마다 아래 양식을 복사해 작성합니다. 도메인별로 `###` 제목을 묶어 두면 찾기 쉽습니다.

### 회원

### [USR-01] 이메일 중복 확인

`GET /api/users/check-email`

- **설명** : 회원가입 화면의 "이메일 중복 확인" 버튼에서 호출합니다. 가입 시에도 서버에서 한번 더 검사합니다.
- **인증 / 권한** : 불필요
- **관련 수용 기준** : 중복 이메일 가입 시 409 응답 (USR-01)

**Path / Query Parameter**

| 이름 | 위치 | 타입 | 필수 | 설명 |
|---|:---:|---|:---:|---|
| email | query | String | O | 확인할 이메일 |


**Response** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| available | Boolean | 사용 가능 여부 |

```json
{
  "data": {
	"available": true
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 400 | VALIDATION_ERROR | 이메일 형식이 아님 |



### [USR-01] 회원가입

`POST /api/users`

- **설명** : 일반 회원(`USER`)으로 가입합니다. 비밀번호는 BCrypt로 해시해 저장하고, 원문은 어디에도 남기지 않습니다.
- **인증 / 권한** : 불필요
- **관련 수용 기준** : 중복 이메일 가입 시 409, 비밀번호 규칙 위반 시 400 (USR-01)


**Request Body**

| 필드 | 타입 | 필수 | 제약 조건 | 설명 |
|---|---|:---:|---|---|
| email | String | O | 이메일 형식 | 로그인 아이디 |
| password | String | O | 8자 이상, 영문 · 숫자 · 특수문자 포함 | 비밀번호 |
| passwordConfirm | String | O | password 와 동일 | 비밀번호 확인 |
| name | String | O | 1~20자 | 이름 |
| phone | String | O | 010-0000-0000 형식 | 휴대폰 번호 |

```json
{
	"email": "test@gmail.com",
	"password": "test!12345",
	"name": "테스터",
	"phone": "010-1234-5678"
}
```

**Response** `201 Created`

| 필드 | 타입 | 설명 |
|---|---|---|
| userId | Long | 회원 ID |
| email | String | 이메일 |
| name | String | 이름 |
| role | String | 권한 (USER) |
| createdAt | String | 가입 일시 |

```json
{
  "data": {
	"userId": 1,
	"email": "test@gmail.com",
	"name": "테스터",
	"role": "USER",
	"createdAt": "2026-12-09 22:45:00"
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 400 | VALIDATION_ERROR | 비밀번호 규칙 위반, 비밀번호 확인 불일치, 이메일 · 휴대폰 형식 오류, 필수값 누락 |
| 409 | DUPLICATE_EMAIL | 이미 가입된 이메일 |


### [USR-02] 로그인

`POST /api/auth/login`

- **설명** : 이메일과 비밀번호로 로그인하고 AccessToken과 Refresh Token을 발급합니다. Refresh Token은 Redis에 저장합니다.
  같은 계정으로 5회 연속 실패하면 10분간 로그인을 막고 남은 시간을 안내합니다. 로그인에 성공하면 실패 횟수를 초기화합니다.
- **인증 / 권한** : 불필요
- **관련 수용 기준** : 로그인 성공 시 토큰 발급 (USR-02), 5회 연속 실패 시 10분 잠금 (기획안의 로그인 실패 제한)


**Request Body**

| 필드 | 타입 | 필수 | 제약 조건 | 설명 |
|---|---|:---:|---|---|
| email | String | O | 이메일 형식 | 로그인 아이디 |
| password | String | O |  | 비밀번호 |
```json
{
	"email": "test@gmail.com",
	"password": "test!12345"
}
```

**Response** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| accessToken | String | Access Token |
| refreshToken | String | Refresh Token |
| accessTokenExpiresIn | Long | Access Token 남은 유효 시간(초) |

```json
{
  "data": {
	"accessToken": "eyJhbGciOiJIUzI1NiJ9...",
	"refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
	"accessTokenExpiresIn": 1800
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 400 | VALIDATION_ERROR | 필수값 누락 |
| 401 | LOGIN_FAILED | 이메일 또는 비밀번호 불일치 (어느 쪽이 틀렸는지 구분하지 않음) |
| 423 | ACCOUNT_LOCKED | 5회 연속 실패로 잠금 상태. 메시지에 남은 시간 포함 (예: "로그인 5회 실패로 계정이 잠겼습니다. 9분 40초 후 다시 시도해 주세요.") |


### [USR-02] 토큰 재발급

`POST /api/auth/reissue`

- **설명** : Access Token이 만료되면 Refresh Token으로 새 토큰을 발급받습니다.
  재발급 시 Refresh Token도 새로 발급하고(Rotation), 이전 토큰은 Redis에서 삭제합니다.
- **인증 / 권한** : 불필요 (Refresh Token으로 확인)
- **관련 수용 기준** : 만료된 Access Token으로 요청하면 401, Refresh Token으로 재발급 가능 (USR-02)

**Request Body**

| 필드 | 타입 | 필수 | 제약 조건 | 설명 |
|---|---|:---:|---|---|
| refreshToken | String | O | | 로그인 · 이전 재발급에서 받은 Refresh Token |

```json
{
	"refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

**Response** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| accessToken | String | 새 Access Token |
| refreshToken | String | 새 Refresh Token |
| accessTokenExpiresIn | Long | Access Token 남은 유효 시간(초) |

```json
{
  "data": {
	"accessToken": "eyJhbGciOiJIUzI1NiJ9...",
	"refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
	"accessTokenExpiresIn": 1800
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 400 | VALIDATION_ERROR | 필수값 누락 |
| 401 | INVALID_REFRESH_TOKEN | 만료되었거나 Redis에 없는 (폐기된) Refresh Token |


### [USR-03] 관리자 권한 부여

`PATCH /api/admin/users/{userId}/role`

- **설명** : 기존 관리자가 특정 회원에게 관리자(ADMIN) 권한을 부여하거나 회수합니다. 최초 관리자 계정은 Flyway 시드 데이터로 만듭니다. 자기 자신은 권한은 변경할 수 없습니다.
  /api/admin/ 경로는 모두 ADMIN 권한이 필요합니다.
- **인증 / 권한** : 로그인 필요 / ADMIN
- **관련 수용 기준** : 일반 회원이 관리자 API를 호출하면 403 (USR-03)

**Path / Query Parameter**

| 이름 | 위치 | 타입 | 필수 | 설명 |
|---|:---:|---|:---:|---|
| userId | path | Long | O | 권한을 변경할 회원 ID |

**Request Header**

| 이름 | 필수 | 설명 |
|---| ---|---|
| Authorization | O | Bearer {accessToken} |

**Request Body**

| 필드 | 타입 | 필수 | 제약 조건 | 설명 |
|---|---|:---:|---|---|
| role | String | O | USER / ADMIN | 변경할 권한 |

```json
{
	"role": "ADMIN"
}
```

**Response** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| userId | Long | 회원 ID |
| email | String | 이메일 |
| role | String | 변경된 권한 |

```json
{
  "data": {
    "userId": 7,
    "email": "test@gmail.com",
    "role": "ADMIN"
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 400 | VALIDATION_ERROR | 허용되지 않은 role 값 |
| 400 | CANNOT_CHANGE_OWN_ROLE | 자기 자신의 권한 변경 시도 |
| 401 | UNAUTHORIZED / EXPIRED_TOKEN | 토큰 없음 또는 만료 |
| 403 | FORBIDDEN | 일반 회원이 호출 |
| 404 | NOT_FOUND_USER | 없는 회원 |


### 상품

### [PRD-01] 상품 등록

`POST /api/admin/products`

- **설명** : 관리자가 상품을 등록합니다. 옵션 JSON의 마지막 단계 조합마다 SKU를 자동으로 만들고, SKU 별 재고를 저장합니다. 옵션이 없는 상품은 `options` 없이 `stock` 을 보내면 `DEFAULT` SKU 1개가 생깁니다.
- **인증 / 권한** : 로그인 필요 / ADMIN
- **관련 수용 기준** : 옵션 JSON 으로 SKU 자동 생성, SKU 별 재고 저장 (PRD-01)

**Request Body**

| 필드 | 타입 | 필수 | 제약 조건 | 설명 |
|---|---|:---:|---|---|
| name | String | O | 100자 이하 | 상품명 |
| price | Integer | O | 1 이상 | 판매가 |
| category | String | O | 50자 이하 | 카테고리 |
| description | String | O | | 설명 |
| imageUrl | String | O | 500자 이하 | 이미지 URL |
| tags | String[] | O | 1~10개, 각 30자 이하 | 태그 |
| options | Object | △ | 옵션 단계 최대 5개, 조합 최대 100개, 이름 · 값에 `:` `\|` 불가 | 옵션 JSON. 없으면 stock 필수 |
| stock | Integer | △ | 0 이상 | 옵션이 없는 상품의 재고. options 와 함께 보낼 수 없음 |

```json
{
  "name": "무선 블루투스 마우스",
  "price": 29900,
  "category": "전자기기",
  "description": "조용한 클릭",
  "imageUrl": "https://img.dailymall.com/mouse.png",
  "tags": ["무선", "블루투스"],
  "options": {"색상": {"네이비": {"사이즈": {"M": 10, "L": 5}}, "블랙": {"사이즈": {"M": 20}}}}
}
```

**Response** `201 Created`

| 필드 | 타입 | 설명 |
|---|---|---|
| productId | Long | 상품 ID |
| name / price / category / tags | | 등록한 값 |
| status | String | ON_SALE / SOLD_OUT / DISCONTINUED |
| skus[].skuId | Long | SKU ID |
| skus[].skuCode | String | P{productId}-{순번 3자리} |
| skus[].optionValues | Object | 옵션 조합 (예 : {"색상": "네이비", "사이즈": "M"}) |
| skus[].stock | Integer | 재고 (관리자 응답에만 노출) |
| skus[].active | Boolean | 판매 가능한 SKU 인지 |
| createdAt | String | 등록 일시 |

```json
{
  "data": {
    "productId": 12,
    "name": "무선 블루투스 마우스",
    "price": 29900,
    "category": "전자기기",
    "status": "ON_SALE",
    "tags": ["무선", "블루투스"],
    "skus": [
      {"skuId": 31, "skuCode": "P12-001", "optionValues": {"색상": "네이비", "사이즈": "M"}, "stock": 10, "active": true},
      {"skuId": 32, "skuCode": "P12-002", "optionValues": {"색상": "네이비", "사이즈": "L"}, "stock": 5, "active": true},
      {"skuId": 33, "skuCode": "P12-003", "optionValues": {"색상": "블랙", "사이즈": "M"}, "stock": 20, "active": true}
    ],
    "createdAt": "2026-12-21 21:30:00"
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 400 | VALIDATION_ERROR | 필수값 누락, 길이 · 범위 위반 |
| 400 | INVALID_PRODUCT_OPTION | 옵션 JSON 형식 위반, options 와 stock 동시 전송, 둘 다 없음 |
| 401 | UNAUTHORIZED / EXPIRED_TOKEN | 토큰 없음 또는 만료 |
| 403 | FORBIDDEN | 일반 회원이 호출 |


### [PRD-01] 상품 수정

`PUT /api/admin/products/{productId}`

- **설명** : 상품 정보를 전체 교체합니다. 옵션은 조합(option_key)으로 기존 SKU 와 비교합니다. 유지된 조합은 재고만 갱신하고, 새 조합은 SKU 를 만들고, 빠진 조합은 주문 이력 보존을 위해 삭제하지 않고 비활성화합니다. 비활성 조합이 다시 들어오면 같은 SKU 를 재활성화합니다. 가격 · 재고가 실제로 바뀐 경우에만 이력을 남깁니다.
- **인증 / 권한** : 로그인 필요 / ADMIN
- **관련 수용 기준** : 옵션 JSON 으로 SKU 자동 생성, SKU 별 재고 저장 (PRD-01)

**Path / Query Parameter**

| 이름 | 위치 | 타입 | 필수 | 설명 |
|---|:---:|---|:---:|---|
| productId | path | Long | O | 수정할 상품 ID |

**Request Body** : 상품 등록과 같음

**Response** `200 OK` : 상품 등록 응답과 같음

**Error** : 상품 등록 에러 + 아래

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 404 | NOT_FOUND_PRODUCT | 없는 상품 |


### [PRD-02] 상품 목록 조회

`GET /api/products`

- **설명** : 판매 종료 상품을 제외한 상품 목록을 한 페이지 20건으로 조회합니다. 일시 품절 상품은 목록에 포함됩니다.
  목록에는 SKU 를 포함하지 않습니다 (상세에서 조회).
- **인증 / 권한** : 불필요
- **관련 수용 기준** : 페이지 크기 20, 판매 종료 상품 목록 제외\

**Path / Query Parameter**

| 이름 | 위치 | 타입 | 필수 | 설명 |
|---|:---:|---|:---:|---|
| category | query | String | X | 카테고리 필터 |
| sort | query | String | X | LATEST(기본) / PRICE_ASC / PRICE_DESC / SALES |
| page | query | Integer | X | 0부터, 기본 0 (페이지 크기는 20 고정) |

**Response** `200 OK` : 페이지 응답 형식, content 의 각 항목

| 필드 | 타입 | 설명 |
|---|---|---|
| productId | Long | 상품 ID |
| name / price / category / imageUrl | | 상품 정보 |
| status | String | ON_SALE / SOLD_OUT |
| createdAt | String | 등록 일시 |

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 400 | VALIDATION_ERROR | 없는 정렬 값, 음수 페이지 |


### [PRD-02] 상품 상세 조회

`GET /api/products/{productId}`

- **설명** : 상품 상세와 활성 SKU 를 조회합니다. 재고 수량은 노출하지 않고 상품 상태로만 표시합니다.
- **인증 / 권한** : 불필요
- **관련 수용 기준** : 재고는 품절 / 품절 임박만 표시

**Path / Query Parameter**

| 이름 | 위치 | 타입 | 필수 | 설명 |
|---|:---:|---|:---:|---|
| productId | path | Long | O | 상품 ID |

**Response** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| productId / name / price / category / description / imageUrl / tags | | 상품 정보 |
| status | String | ON_SALE / SOLD_OUT / DISCONTINUED |
| purchasable | Boolean | 판매 중일 때만 true |
| skus[].skuId | Long | 주문할 때 보내는 SKU ID |
| skus[].optionValues | Object | 옵션 조합 |
| skus[].stockStatus | String | AVAILABLE / LOW_STOCK / SOLD_OUT |
| createdAt | String | 등록 일시 |

```json
{
  "data": {
    "productId": 12,
    "name": "무선 블루투스 마우스",
    "price": 29900,
    "status": "ON_SALE",
    "purchasable": true,
    "skus": [
      {"skuId": 31, "optionValues": {"색상": "네이비", "사이즈": "M"}, "stockStatus": "AVAILABLE"},
      {"skuId": 32, "optionValues": {"색상": "네이비", "사이즈": "L"}, "stockStatus": "LOW_STOCK"}
    ]
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 404 | NOT_FOUND_PRODUCT | 없는 상품 |


### 포인트

### [PNT-01] 포인트 충전 신청

`POST /api/points/charges`

- **설명** : 무통장 입금 후 충전을 신청합니다. 관리자가 승인하기 전까지 잔액과 원장에 반영되지 않습니다.
- **인증 / 권한** : 로그인 필요 / USER
- **관련 수용 기준** : 관리자 승인 전 잔액 미반영

**Request Body**

| 필드 | 타입 | 필수 | 제약 조건 | 설명 |
|---|---|:---:|---|---|
| amount | Integer | O | 1,000 ~ 1,000,000 | 충전 금액 |
| depositorName | String | O | 20자 이하 | 입금자명 |

```json
{"amount": 50000, "depositorName": "홍길동"}
```

**Response** `201 Created`

| 필드 | 타입 | 설명 |
|---|---|---|
| chargeId | Long | 충전 신청 ID |
| userId / amount / depositorName | | 신청 정보 |
| status | String | REQUESTED |
| approvedBy / approvedAt | | 승인 전에는 null |
| createdAt | String | 신청 일시 |

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 400 | VALIDATION_ERROR | 금액 범위 위반, 입금자명 누락 |
| 401 | UNAUTHORIZED / EXPIRED_TOKEN | 토큰 없음 또는 만료 |


### [PNT-01] 포인트 충전 승인

`PATCH /api/admin/points/charges/{chargeId}/approve`

- **설명** : 관리자가 입금을 확인한 뒤 승인합니다. 승인 시 충전 포인트(유효기간 없음)를 지급하고 원장에 CHARGE 로 기록합니다. 비관적 락으로 처리하므로 같은 신청을 동시에 승인해도 한 번만 반영됩니다.
- **인증 / 권한** : 로그인 필요 / ADMIN
- **관련 수용 기준** : 관리자 승인 전 잔액 미반영 (PNT-01)

**Path / Query Parameter**

| 이름 | 위치 | 타입 | 필수 | 설명 |
|---|:---:|---|:---:|---|
| chargeId | path | Long | O | 충전 신청 ID |

**Response** `200 OK` : 충전 신청 응답과 같음 

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 401 | UNAUTHORIZED / EXPIRED_TOKEN | 토큰 없음 또는 만료 |
| 403 | FORBIDDEN | 일반 회원이 호출 |
| 404 | NOT_FOUND_POINT_CHARGE | 없는 충전 신청 |
| 409 | ALREADY_PROCESSED_CHARGE | 이미 승인된 신청 |


### [PNT-03] 내 포인트 잔액 · 원장 조회

`GET /api/points/me`

- **설명** : 내 포인트 잔액과 최근 원장 20건을 조회합니다.
- **인증 / 권한** : 로그인 필요 / USER
- **관련 수용 기준** : 모든 변동 원장 기록, 잔액 = 원장 합계

**Response** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| balance | Integer | 현재 잔액 |
| recentLedgers[].ledgerId | Long | 원장 ID |
| recentLedgers[].type | String | CHARGE / EARN / USE / REFUND / EXPIRE |
| recentLedgers[].pointType | String | CHARGE / EARN / EVENT |
| recentLedgers[].amount | Integer | 변동 금액 (+ / -) |
| recentLedgers[].balanceAfter | Integer | 변동 후 잔액 |
| recentLedgers[].orderId | Long | 관련 주문|
| recentLedgers[].expiresAt | String | 소멸 예정 |
| recentLedgers[].createdAt | String | 기록 일시 |

```json
{
  "data": {
    "balance": 50000,
    "recentLedgers": [
      {"ledgerId": 1, "type": "CHARGE", "pointType": "CHARGE", "amount": 50000, "balanceAfter": 50000,
       "orderId": null, "expiresAt": null, "createdAt": "2026-12-27 15:20:00"}
    ]
  }
}
```

**Error**

| HTTP 상태 | errorCode | 발생 상황 |
|:---:|---|---|
| 401 | UNAUTHORIZED / EXPIRED_TOKEN | 토큰 없음 또는 만료 |