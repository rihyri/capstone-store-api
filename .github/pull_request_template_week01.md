### 🚩 제목 : 제목을 다음 컨벤션에 맞춰 작성해주세요.

- [1주차] 커머스_OPS-01·USR-01 설계 문서와 프로젝트 골격_이혜리

----

### 📌 프로젝트 정보 (필수)

- 주차 : 1주차
- 주제 : 커머스
- 아키텍처 : 모듈러 모놀리스
- 작업 브랜치 : `work/hyeri_L` → 제출 브랜치 : `project/hyeri_L`
- 관련 도메인(모듈 또는 서비스) : 공통(global), 회원

----

### 📅 이번 주 수행 기능 개발 목록 (필수)

- [ x ] 개발 플랜 작성 (설계) : development_plan.md 
- [ x ] API 문서 작성 (설계) : api_spec.md 공통 규칙 · API 목록 · 회원 상세
- [ x ] ERD 설계 (설계) : 회원 · 상품 · SKU · 이력
- [ x ] 프로젝트 생성, 패키지 구조, 의존성 관리
- [ x ] OPS-01 docker-compose(MySQL, Redis), yml 설정 (Must)
- [ x ] USR-01 Flyway 설정, V1 users 테이블 (Must)
- [ x ] 공통 응답 · ErrorCode · 전역 예외 핸들러 · Swagger 설정

**다음 주 계획**

- USR-01 회원가입 API + 테스트 (중복 이메일 409, 비밀번호 규칙 위반 400)
- USR-02 Spring Security · JWT 발급/검증 필터, 로그인, Refresh Token Redis 저장 · 재발급, 실패 10분 잠금
- USR-03 권한 부여 API, 일반 회원의 관리자 API 호출 시 403
- 여유가 있으면 PRD-01 상품 테이블까지

----

### 📝 작업 내용 (필수) : 이번에 작업한 내용을 설명해주세요

- 1. Gradle + 도메인 패키지('domain/*', 'global/*') 구조로 프로젝트 생성 (Spring Boot)
- 2. docker-compose로 MySQL 8.0, Redis 7 로컬 실행 환경 구성
- 3. Flyway 도입, 'V1__create_users.sql'로 users 테이블 생성
    - 'ddl-auto'를 'validate'로, 스키마는 Flyway 로만 관리
- 4. 공통 응답 형식 구현
    - 성공 {"data":...}, 실패 {"error": {"errorCode", "errorMessage"}} 
    - 페이지 응답 미리 구현 'pageResponse' (content, pageNumber, pageSize, totalElements, totalPages) 
- 5. 예외 처리 구현
    - 'ErrorCode' num (HTTP 상태 + 기본 메시지)
    - GlobalExceptionHandler : 비즈니스 예외, 검증 실패, 잘못된 JSON, 그 외 응답
    - '@WebMvcTest'로 공통 응답 · 예외 형식 테스트 5건 작성
- 6. User 엔티티, Role enum, BaseTimeEntity, JpaConfig 작성
----

### 🔒 고민이 되었던 부분과 어떻게 대응하셨는지 남겨주세요 (선택)

- 아키텍처 선택 : 4~5주 안에 Must를 끝내는 것을 우선해, 멀티모듈 대신 더 익숙한 단일 모듈을 선택했습니다. 이후 시간이 된다면 사용량이 많은 서비스부터 분리가 가능하도록 하겠습니다.
- @EnableJpaAuditing 위치 : 메인 클래스에 두면 '@WebMvcTest'가 JPA 설정을 찾다가 실패하였어서 'JpaConfig'로 분리했습니다.

----

### 💬 리뷰 요구사항 (선택) : 리뷰어가 특별히 봐주었으면 하는 부분이 있다면 작성해주세요

- 'ErrorCode'를 도메인 구분 없이 enum 하나로 관리하고 있습니다. 도메인이 늘어나면 도메인별로 나눠야할지 궁금합니다.

----

### ☑️ 제출 전 확인
- [ ] PR 제목이 컨벤션에 맞고 주차가 적혀 있습니다.
- [ ] `work/` 브랜치에서 `project/` 브랜치로 PR 을 생성했습니다.
- [ ] 이번 주 수행 기능 개발 목록을 개발 플랜과 맞춰 작성했습니다.
- [ ] 로컬에서 빌드와 테스트가 모두 통과합니다.
- [ ] (docker-compose 구성 이후) `docker compose up` 으로 실행해 동작을 확인했습니다.
- [ ] 비밀번호, 토큰, API 키 같은 민감 정보가 코드와 설정 파일에 포함되지 않았습니다.
- [ ] API 가 바뀌었다면 API 문서(`docs/api_spec.md`)와 Swagger 에 반영했습니다.
- [ ] PR 링크를 프로캠프 사이트에 제출했습니다.
