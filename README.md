# BookLog (북로그)

![CI](https://github.com/lasldl/booklog/actions/workflows/ci.yml/badge.svg)

책을 검색해 내 서재에 담고 독서 기록을 남기며, 같은 책을 읽는 사람들과 독서모임을 만드는 서비스입니다.

- 개발 인원: 1명 (백엔드)
- 개발 기간: 2026.11 ~ 진행 중

<br>

## 핵심 성과

- **동시성**: 독서모임 동시 승인 시 정원이 초과되는 문제를 동시성 테스트로 재현하고, 비관적 락·낙관적 락·조건부 UPDATE를 같은 테스트로 비교해 비관적 락으로 해결
- **성능**: 목록 API에 페이징과 복합 인덱스를 적용해 공개 기록 목록의 평균 응답 시간을 **157.68ms → 2.60ms**, 처리량을 **63.1 → 3,791.8 req/s**로 개선 (k6, 로컬 측정)
- **안정성**: 외부 API(카카오)에 타임아웃과 장애 응답 변환을 적용하고, 외부 호출을 트랜잭션 밖으로 분리해 DB 커넥션 점유를 방지
- **보안**: refresh token을 무작위 값으로 발급해 해시로만 저장하고 재발급마다 교체(rotation), 비공개 데이터는 존재 여부도 드러나지 않도록 404로 응답

<br>

## 목차

1. [주요 기능](#주요-기능)
2. [기술 스택](#기술-스택)
3. [ERD](#erd)
4. [API](#api)
5. [인가 정책](#인가-정책)
6. [주요 설계 결정](#주요-설계-결정)
7. [트러블슈팅](#트러블슈팅)
8. [테스트](#테스트)
9. [실행 방법](#실행-방법)
10. [앞으로 할 일](#앞으로-할-일)

<br>

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| 회원 | 회원가입, 로그인, JWT access token + refresh token 발급, 토큰 재발급(rotation), 로그아웃 |
| 책 검색 | 카카오 책 검색 API로 검색, 13자리 ISBN이 있는 책만 결과로 제공 |
| 서재 | ISBN으로 책 담기, 독서 상태(읽을 책 / 읽는 중 / 완독) 관리, 시작일·완독일 자동 기록 |
| 기록·리뷰 | 서재에 담은 책에 기록 작성, 별점이 있으면 리뷰로 취급, 공개/비공개 설정 |
| 독서모임 | 모임 생성(생성자가 모임장), 참가 신청·취소, 모임장의 승인·거절, 정원이 차면 자동 마감 |

<br>

## 기술 스택

| 영역 | 기술 |
| --- | --- |
| Language / Framework | Java 21, Spring Boot 4.2 |
| Data | Spring Data JPA (Hibernate 7), MySQL 8.4 |
| Security | Spring Security, JWT (jjwt 0.13) |
| External API | 카카오 책 검색 API (`RestClient`) |
| Test | JUnit 5, Mockito, AssertJ, Testcontainers 2.0, MockRestServiceServer |
| Performance | k6 |
| Infra / CI | Docker, Docker Compose, GitHub Actions |
| Docs | springdoc-openapi (Swagger UI) |

<br>

## ERD

```mermaid
erDiagram
    member ||--o{ shelf_item : "담는다"
    member ||--o{ reading_record : "작성한다"
    member ||--o{ reading_group : "모임장"
    member ||--o{ group_application : "신청한다"
    member ||--o{ refresh_token : "보유한다"
    book ||--o{ shelf_item : ""
    book ||--o{ reading_record : ""
    book ||--o{ reading_group : "대상 책"
    reading_group ||--o{ group_application : ""

    member {
        bigint id PK
        varchar login_id UK
        varchar password
        varchar nickname
    }
    book {
        bigint id PK
        varchar isbn UK "13자리"
        varchar title
        varchar authors
    }
    shelf_item {
        bigint id PK
        bigint member_id
        bigint book_id FK
        enum status "WANT_TO_READ, READING, FINISHED"
        date started_at
        date finished_at
    }
    reading_record {
        bigint id PK
        bigint member_id FK
        bigint book_id FK
        text content
        int rating "null이면 일반 기록"
        enum visibility "PUBLIC, PRIVATE"
    }
    reading_group {
        bigint id PK
        bigint leader_id FK
        bigint book_id FK
        int capacity
        int current_count
        enum status "RECRUITING, CLOSED"
    }
    group_application {
        bigint id PK
        bigint group_id FK
        bigint member_id FK
        enum status "PENDING, APPROVED, REJECTED"
    }
    refresh_token {
        bigint id PK
        bigint member_id
        varchar token_hash UK "SHA-256"
        datetime expires_at
    }
```

| 테이블 | 제약 조건 · 인덱스 | 목적 |
| --- | --- | --- |
| `shelf_item` | UNIQUE `(member_id, book_id)` | 같은 책 중복 담기 방지 |
| `group_application` | UNIQUE `(group_id, member_id)` | 같은 모임 중복 신청 방지 |
| `reading_record` | INDEX `(book_id, visibility, created_at)` | 책별 공개 기록 최신순 조회 |
| `reading_group` | INDEX `(status, created_at)` | 모집 상태별 모임 최신순 조회 |

<br>

## API

모든 API는 `/api/v1` 아래에 있으며, 오류 응답은 `{"code": "...", "message": "..."}` 형식으로 통일했습니다.

| 도메인 | 메서드 | 경로 | 권한 |
| --- | --- | --- | --- |
| 인증 | POST | `/auth/signup`, `/auth/login`, `/auth/token/refresh`, `/auth/logout` | 없음 |
| 회원 | GET | `/members/me` | 로그인 |
| 책 | GET | `/books/search?query=&page=&size=` | 로그인 |
| 서재 | POST, GET | `/shelf`, `/shelf?status=` | 로그인 |
| 서재 | PATCH, DELETE | `/shelf/{id}/status`, `/shelf/{id}` | 본인 |
| 기록 | POST | `/records` | 로그인 |
| 기록 | GET | `/records/{id}` | 공개는 누구나, 비공개는 본인 |
| 기록 | GET | `/members/me/records` | 로그인 |
| 기록 | GET | `/books/{bookId}/records?page=&size=` | 누구나 (공개 기록만) |
| 기록 | PATCH, DELETE | `/records/{id}` | 본인 |
| 모임 | POST | `/groups` | 로그인 |
| 모임 | GET | `/groups?bookId=&status=&page=&size=`, `/groups/{id}` | 누구나 |
| 모임 | PATCH | `/groups/{id}/close` | 모임장 |
| 신청 | POST | `/groups/{id}/applications` | 로그인 |
| 신청 | DELETE | `/groups/{id}/applications/me` | 본인 (대기 중일 때) |
| 신청 | GET | `/groups/{id}/applications?status=` | 모임장 |
| 신청 | POST | `/groups/{id}/applications/{applicationId}/approve`, `.../reject` | 모임장 |

- 상태 코드: 생성 201, 삭제 204, 잘못된 요청 400, 인증 실패 401, 권한 없음 403, 없음 404, 중복·정원 초과 등 상태 충돌 409, 외부 API 장애 503
- 페이징: `page`는 1부터 시작, `size`는 기본 20·최대 50이며, 응답은 `{"content": [...], "page": 1, "size": 20, "hasNext": true}` 형식입니다.

<br>

## 인가 정책

| 대상 | 조회 | 수정·삭제 | 권한이 없을 때 |
| --- | --- | --- | --- |
| 서재 | 본인 | 본인 | **404** |
| 공개 기록 | 누구나 (비로그인 포함) | 본인 | 수정·삭제 시 **404** |
| 비공개 기록 | 본인 | 본인 | **404** |
| 독서모임 | 누구나 (비로그인 포함) | 모임장 | **403** |

- **서재와 기록은 404, 모임은 403으로 응답합니다.** 남의 비공개 기록에 403을 주면 "그 번호의 기록이 존재한다"는 정보가 드러납니다. 그래서 숨겨야 할 데이터는 "없음"과 구분할 수 없도록 404를 사용했습니다. 반면 모임은 누구나 볼 수 있는 공개 정보라 숨길 이유가 없어, 권한 부족을 그대로 알려주는 403을 사용했습니다.
- **Security와 서비스의 역할을 나눴습니다.** Security는 "이 주소에 로그인이 필요한가"만 판단하고, "이 데이터를 볼 수 있는가"는 서비스가 판단합니다. 예를 들어 `GET /records/{id}`는 Security에서 공개로 열어 두고, 비공개 기록은 엔티티의 `isVisibleTo()`가 걸러냅니다.
- **본인 확인 통로를 하나로 모았습니다.** `findByIdAndMemberId`처럼 "이 ID이면서 내 것인 데이터"만 조회하는 메서드를 거치게 해서, 기능을 추가할 때 권한 확인을 빠뜨릴 여지를 줄였습니다.
- 회원 ID는 항상 JWT에서 꺼낸 값(`@AuthenticationPrincipal`)만 사용하며, 요청 본문이나 경로로 받지 않습니다.

<br>

## 주요 설계 결정

### 책 정보는 ISBN만 받고 서버가 다시 조회
서재에 담을 때 클라이언트는 ISBN만 보냅니다. 제목, 저자 같은 정보를 클라이언트에게 받으면 잘못된 책 정보가 저장될 수 있어서, 서버가 ISBN으로 카카오 API를 다시 조회해 저장합니다. 이미 저장된 책은 DB에서 바로 가져와 외부 API 호출을 줄입니다.

### refresh token은 무작위 값 + 해시 저장 + rotation
- JWT는 한 번 발급하면 만료 전까지 취소할 수 없어서, refresh token은 32바이트 무작위 값으로 만들고 DB에 저장해 로그아웃 시 즉시 무효화합니다.
- DB에는 원문이 아닌 SHA-256 해시만 저장해, DB가 유출되어도 저장된 값으로 토큰을 사용할 수 없습니다.
- 재발급할 때마다 기존 토큰을 삭제하고 새 토큰을 발급해, 한 번 사용한 refresh token은 다시 쓸 수 없습니다.

### 로그인 실패 원인을 구분하지 않음
"없는 아이디"와 "틀린 비밀번호"를 같은 메시지로 응답해, 응답만으로 가입된 아이디를 알아낼 수 없게 했습니다.

### 상태 규칙은 엔티티 안에
독서 상태에 따른 날짜 기록(`ShelfItem.changeStatus`), 정원 확인과 자동 마감(`ReadingGroup.increaseCount`), 신청 상태 전환(`GroupApplication.approve`) 같은 규칙을 엔티티 안에 두었습니다. 상태만 따로 바꾸는 방법이 없어 규칙이 항상 함께 적용되고, DB 없이 순수 단위 테스트로 검증할 수 있습니다.

### 필수 설정은 시작 단계에서 검증
카카오 API 키, JWT 서명 키 같은 필수 설정을 `@Validated` 설정 클래스로 관리합니다. 값이 비어 있거나 서명 키가 32자보다 짧으면 요청 시점이 아니라 **서버 시작 단계에서** 실패합니다.

<br>

## 트러블슈팅

### 1. 독서모임 동시 승인 시 정원 초과

#### 문제
모임장이 참가 신청을 승인하면 모임 인원(`current_count`)을 1 늘리고, 정원이 차면 모집을 마감합니다. 처음 구현은 다음과 같았습니다.

```java
// ReadingGroup
public void increaseCount() {
    if (currentCount >= capacity) {
        throw new GroupFullException();
    }
    this.currentCount++;
}
```

요청이 하나씩 들어올 때는 정상이지만, **"인원 확인"과 "1 증가"가 별도로 일어나기 때문에** 승인 요청이 동시에 들어오면 정원을 넘길 수 있다고 판단했습니다.

#### 재현
Testcontainers로 실제 MySQL을 띄우고, 정원 3명(모임장 포함 1명, 남은 자리 2개)인 모임에 대기 신청 10건을 만든 뒤 10개 스레드로 **동시에 승인**하는 테스트를 작성했습니다. `CountDownLatch`로 모든 스레드가 준비된 뒤 한꺼번에 출발하게 해서 요청이 최대한 겹치도록 했습니다.

기대 결과는 승인 2건 성공, 8건 실패(정원 초과)입니다.

```
승인 성공 10건, 실패 0건 / current_count=2, 실제 승인 인원=11 (정원 3)
```

#### 원인
SQL 로그를 확인한 결과, 두 가지 문제가 동시에 발생했습니다.

1. **정원 초과**: 10개 트랜잭션이 거의 동시에 모임을 조회해 모두 `current_count=1`을 읽었고, 모두 "자리가 남았다"고 판단해 승인했습니다. 실제 참가자는 정원 3명을 넘은 11명이 됐습니다.
2. **갱신 손실(Lost Update)**: 각 트랜잭션이 자신이 읽은 1에 1을 더한 2를 저장해 서로의 증가를 덮어썼습니다. 그 결과 `current_count`는 2로, 실제 참가자 수(11명)와 맞지 않았습니다.

#### 해결 방법 비교
같은 테스트로 세 가지 방법을 비교했습니다. 비교용 구현은 실험 브랜치(`experiment/optimistic-lock`, `experiment/conditional-update`)에 남겨 두었습니다.

| 방법 | 승인 성공 | current_count | 실제 승인 인원 | 테스트 |
| --- | --- | --- | --- | --- |
| 개선 전 | 10건 | 2 | 11명 | 실패 (정원 초과) |
| 비관적 락 (`SELECT ... FOR UPDATE`) | 2건 | 3 | 3명 | 통과 |
| 낙관적 락 (`@Version`) | 1건 | 2 | 2명 | 실패 (자리가 남았는데 거절) |
| 조건부 UPDATE (`WHERE current_count < capacity`) | 2건 | 3 | 3명 | 통과 |

- **낙관적 락**: 10개 트랜잭션이 모두 버전 0을 읽고 시작해, 가장 먼저 저장한 1건만 성공하고 나머지 9건은 충돌로 실패했습니다. 정원 초과는 막았지만 자리가 1개 남았는데도 승인이 거절됐습니다. 해결하려면 트랜잭션 밖에서 재시도하는 로직이 필요하고, 충돌이 몰릴수록 재시도가 반복됩니다.
- **조건부 UPDATE**: 확인과 증가를 한 SQL에서 처리해 잠금 시간이 가장 짧습니다. 하지만 정원 규칙이 엔티티에서 SQL로 옮겨가 도메인 단위 테스트가 실제 규칙을 검증하지 못하게 됩니다.
- **비관적 락**: 모임 행을 잠가 같은 모임의 승인을 순서대로 처리합니다. 엔티티의 규칙은 그대로 두고 조회 방식만 바꿔서 해결했습니다.

#### 선택: 비관적 락
통과한 두 방법 중 비관적 락을 선택했습니다.

1. **같은 신청의 중복 승인까지 막을 수 있습니다.** 모임장이 승인 버튼을 빠르게 두 번 누르면, 조건부 UPDATE 방식은 두 요청 모두 신청을 "대기 중"으로 읽고 인원을 두 번 늘릴 수 있습니다. 비관적 락은 두 번째 요청이 잠금을 기다린 뒤 이미 승인된 최신 상태를 읽어 `APPLICATION_ALREADY_DECIDED`로 거절됩니다.
2. **실제 경합이 크지 않습니다.** 승인은 모임장 한 명만 하는 작업이라 한 모임에 승인이 대량으로 몰리는 상황은 드뭅니다. 조건부 UPDATE의 성능 이점보다, 규칙을 엔티티에 모아 두는 장점이 더 크다고 판단했습니다.

```java
// ReadingGroupRepository
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select g from ReadingGroup g where g.id = :id")
Optional<ReadingGroup> findByIdForUpdate(@Param("id") Long id);
```

#### 결과
```
[여러 신청] 승인 성공 2건 / current_count=3, 실제 승인 인원=3 (정원 3)
[같은 신청] 승인 성공 1건 / current_count=2, 실제 승인 인원=2
```

두 상황을 모두 동시성 테스트(`GroupApprovalConcurrencyTest`)로 검증하고 있습니다.

<br>

### 2. 목록 조회 성능 개선 (페이징 + 인덱스)

#### 측정 환경
- 성능 테스트용 DB를 분리해 회원 1,000명, 책 1,000권, 기록 200,000건, 모임 10,000개를 생성했습니다. 기록은 특정 책 하나에 약 2만 건이 몰리도록 했습니다. (`perf/seed-data.sql`)
- k6로 가상 사용자 10명이 30초 동안 요청하는 조건으로 측정했고, JVM 준비를 위해 두 번 실행한 뒤 두 번째 결과를 사용했습니다. (`perf/*.js`)
- 서버, DB, k6를 모두 같은 로컬 PC에서 실행했으므로 절대값보다는 단계별 변화에 의미가 있습니다.

#### 문제
책의 공개 기록 목록과 모임 목록이 페이징 없이 전체 데이터를 반환하고 있었습니다. 기록 목록은 요청 한 번에 약 2.7MB, 모임 목록은 약 2MB를 응답했습니다.

#### 1단계: 페이징
`Slice` 기반 페이징(기본 20개, 최대 50개)을 적용했습니다. 전체 개수가 필요 없는 목록 화면이라 `count` 쿼리가 없는 `Slice`를 선택했고, 작성 시각이 같은 데이터의 순서가 바뀌지 않도록 `id`를 두 번째 정렬 기준으로 추가했습니다.

모임 목록은 크게 개선됐지만, 기록 목록은 응답이 20개로 줄었는데도 83ms가 걸렸습니다.

#### 원인 분석
`EXPLAIN`으로 확인한 결과, 기록 목록은 `book_id` 외래 키 인덱스로 해당 책의 기록 수만 건을 모두 읽은 뒤 공개 여부로 거르고 전체를 정렬(`Using filesort`)한 다음 21건만 사용하고 있었습니다. `LIMIT`은 정렬이 끝난 뒤에 적용되므로 페이징만으로는 DB 작업량이 줄지 않았습니다.

#### 2단계: 인덱스
조회 조건과 정렬 순서에 맞춘 복합 인덱스를 추가했습니다. 같은 값으로 거르는 컬럼을 앞에, 정렬 컬럼을 뒤에 두었습니다.

```sql
CREATE INDEX idx_record_book_visibility_created ON reading_record (book_id, visibility, created_at);
CREATE INDEX idx_group_status_created ON reading_group (status, created_at);
```

| 쿼리 | 단계 | type | key | Extra |
| --- | --- | --- | --- | --- |
| 기록 목록 | 인덱스 전 | ref | book_id 외래 키 | Using where, Using filesort |
| | 인덱스 후 | ref | idx_record_book_visibility_created | Using where, Backward index scan |
| 모임 목록 | 인덱스 전 | ALL | 없음 | Using where, Using filesort |
| | 인덱스 후 | ref | idx_group_status_created | Using where, Backward index scan |

`EXPLAIN ANALYZE`로 확인한 결과, 옵티마이저는 약 18,758행을 예상했지만 정렬이 필요 없어져 실제로는 인덱스를 역순으로 **21행만 읽고** 종료했으며, 쿼리 실행 시간은 약 0.2ms였습니다.

#### 결과

**책의 공개 기록 목록** (공개 기록 약 1만 5천 건)

| 단계 | 평균 응답 | p95 | 처리량 | 응답 크기 |
| --- | --- | --- | --- | --- |
| 개선 전 | 157.68ms | 187.78ms | 63.1 req/s | 약 2.7MB |
| 페이징 | 83.49ms | 92.27ms | 119.5 req/s | 약 5.8KB |
| 페이징 + 인덱스 | 2.60ms | 3.04ms | 3,791.8 req/s | 약 5.7KB |

**모집 중 모임 목록** (모집 중 약 6,700개)

| 단계 | 평균 응답 | p95 | 처리량 | 응답 크기 |
| --- | --- | --- | --- | --- |
| 개선 전 | 84.26ms | 93.54ms | 118.2 req/s | 약 2MB |
| 페이징 | 4.93ms | 5.72ms | 2,011.4 req/s | 약 6.2KB |
| 페이징 + 인덱스 | 2.58ms | 3.01ms | 3,823.5 req/s | 약 6.2KB |

기록 목록은 평균 응답 시간이 약 98% 감소하고 처리량이 약 60배 증가했습니다. 모임 목록은 페이징이, 기록 목록은 인덱스가 개선의 대부분을 차지했습니다. 응답 데이터의 양이 문제인지, DB가 읽고 정렬하는 양이 문제인지에 따라 효과적인 개선 방법이 달랐습니다.

<br>

### 3. 외부 API 장애가 서비스 전체로 번질 수 있는 문제

#### 문제
카카오 책 검색 API 호출에 타임아웃이 없어, 카카오 서버가 응답하지 않으면 요청 스레드가 무한정 대기하는 상태였습니다. 이런 요청이 쌓이면 스레드와 DB 커넥션이 고갈되어 책 검색과 관계없는 기능까지 멈출 수 있습니다. 또한 카카오 쪽 오류가 그대로 500(`INTERNAL_ERROR`)으로 응답되어, 서버 버그와 외부 서비스 장애를 구분할 수 없었습니다.

#### 해결
- 연결 2초, 응답 3초 타임아웃을 설정했습니다. 평소 응답 시간(약 0.1~0.2초)보다 충분히 넉넉하게 잡았습니다.
- 카카오의 4xx·5xx 응답, 타임아웃, 비정상 응답 본문을 모두 `503 BOOK_API_UNAVAILABLE`로 변환하고, 상세 원인은 서버 로그에만 남겼습니다.
- `MockRestServiceServer`로 서버 오류, 인증 실패, 타임아웃, 빈 응답 상황을 재현해 테스트했습니다.

<br>

### 4. 외부 API 호출 중 DB 커넥션 점유 / 같은 책 동시 첫 등록 충돌

#### 문제
서재에 책을 담는 메서드 전체가 하나의 트랜잭션이었고, DB에 없는 책이면 그 안에서 카카오 API를 호출했습니다. 이 때문에 두 가지 문제가 있었습니다.

1. **커넥션 점유**: 카카오 응답을 기다리는 동안 DB 커넥션을 계속 붙잡고 있어, 카카오가 느려지면 커넥션 풀(기본 10개)이 금방 고갈됩니다.
2. **동시 첫 등록 충돌**: 여러 사람이 DB에 없는 같은 책을 동시에 담으면, 모두 "책 없음"을 확인한 뒤 저장하다가 ISBN 유니크 제약에 걸려 일부 요청이 실패했습니다.

#### 재현
카카오 클라이언트를 `@MockitoBean`으로 바꾸고 응답에 0.1초 지연을 넣은 뒤, 회원 10명이 같은 새 책을 동시에 담는 통합 테스트를 작성했습니다. 카카오 호출 시점에 트랜잭션이 열려 있는지도 `TransactionSynchronizationManager`로 확인했습니다. (`ShelfAddIntegrationTest`)

<!-- 수정 전 테스트 출력을 아래에 붙여넣으세요 -->

#### 해결
- 서재 담기와 책 확보 메서드에서 `@Transactional`을 제거했습니다. 조회와 저장은 각 리포지토리 메서드의 짧은 트랜잭션에서 실행되고, 카카오 호출은 트랜잭션 밖에서 일어납니다.
- 책 저장 중 유니크 제약 위반이 나면 "다른 요청이 먼저 저장했다"고 보고, 저장된 책을 다시 조회해 사용하도록 했습니다.
- 이 방식은 저장이 독립된 트랜잭션이기 때문에 가능합니다. 큰 트랜잭션 안이었다면 제약 위반 순간 전체가 롤백 전용 상태가 되어, 이후 작업이 성공해도 커밋 단계에서 실패합니다.

<!-- 수정 후 테스트 출력을 아래에 붙여넣으세요 -->

<br>

### 5. 설정값이 비어 있어도 서버가 정상 실행되는 문제

#### 문제
카카오 API 호출 시점에 `URI with undefined scheme` 오류가 발생했습니다. 원인은 `application.yml`에서 `kakao:` 설정이 들여쓰기 때문에 `spring:` 아래로 들어가 `spring.kakao.api...`로 읽히고, 정작 `kakao.api.base-url` 값은 비어 있었던 것이었습니다.

더 큰 문제는 **설정이 비어 있는데도 서버가 정상적으로 실행되고, 요청이 들어온 순간에야 실패했다**는 점이었습니다.

#### 해결
설정 클래스에 `@Validated`와 Bean Validation을 적용해, 필수 설정이 비어 있으면 **서버 시작 단계에서 실패**하도록 바꿨습니다.

```java
@Validated
@ConfigurationProperties(prefix = "kakao.api")
public record KakaoProperties(
        @NotBlank String baseUrl,
        @NotBlank String restKey,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout
) {
}
```

이후 JWT 설정에도 같은 방식을 적용했고(`@Size(min = 32)`로 서명 키 길이까지 검증), 실제로 환경 변수 이름 오타(`JWT_SECERT`)를 서버 시작 시점에 바로 발견할 수 있었습니다.

<br>

### 6. 기록 내용 컬럼이 `tinytext`로 생성된 문제

#### 문제
동시성 테스트 로그에서 테이블 생성 SQL을 확인하다가, 기록 내용(`content`) 컬럼이 `tinytext`(최대 255바이트)로 생성된 것을 발견했습니다. 요청 DTO에서는 5000자까지 허용하고 있어, 한글 약 85자를 넘는 기록은 저장 단계에서 오류가 발생할 수 있는 상태였습니다.

`@Lob`만 붙이고 길이를 지정하지 않으면, Hibernate가 기본 길이(255)를 기준으로 MySQL에서 가장 작은 텍스트 타입을 선택하기 때문이었습니다.

#### 해결
컬럼 타입을 명시적으로 지정하고, 이미 생성된 테이블은 직접 변경했습니다. (`ddl-auto: update`는 기존 컬럼의 타입을 바꾸지 않습니다.)

```java
@Column(nullable = false, columnDefinition = "TEXT")
private String content;
```

```sql
ALTER TABLE reading_record MODIFY content TEXT NOT NULL;
```

<br>

### 7. 목록 조회 시 N+1 문제 방지

서재 목록, 기록 목록, 모임 목록은 각 항목마다 책·회원 정보를 함께 보여줍니다. 연관관계를 지연 로딩(`LAZY`)으로 두었기 때문에, 그대로 조회하면 항목 수만큼 추가 쿼리가 발생합니다.

`@EntityGraph`와 `join fetch`로 필요한 연관 데이터를 한 번에 조회하도록 했고, 서재 목록 조회 시 `shelf_item`과 `book`을 join한 **쿼리 1번**만 실행되는 것을 SQL 로그로 확인했습니다.

```java
@EntityGraph(attributePaths = "book")
List<ShelfItem> findByMemberIdOrderByUpdatedAtDesc(Long memberId);
```

<br>

## 테스트

| 종류 | 대상 | 방식 |
| --- | --- | --- |
| 도메인 단위 테스트 | 독서 상태별 날짜 기록, 정원·마감 규칙, 신청 상태 전환, 기록 공개 범위 | 순수 Java (DB 없음) |
| 서비스 단위 테스트 | 책 조회·저장, refresh token 발급·재발급 | Mockito |
| 외부 API 테스트 | 카카오 정상 응답, 서버 오류, 인증 실패, 타임아웃, 빈 응답 | MockRestServiceServer |
| 통합 · 동시성 테스트 | 동시 승인 정원 초과, 같은 신청 중복 승인, 같은 책 동시 첫 등록, 트랜잭션 밖 외부 호출 | Testcontainers (MySQL) |

`main` 브랜치에 푸시하거나 PR을 올리면 GitHub Actions가 전체 테스트를 자동으로 실행합니다.

<br>

## 실행 방법

### 필요 환경
- Java 21
- Docker Desktop

### 환경 변수
프로젝트 최상위 폴더에 `.env` 파일을 만들어 아래 값을 넣습니다. (`.env`는 Git에 포함되지 않습니다.)

```
DB_PASSWORD=MySQL 비밀번호
KAKAO_REST_KEY=카카오 REST API 키
JWT_SECRET=32자 이상의 임의 문자열 (openssl rand -base64 48)
```

### 실행
```bash
docker compose up --build
```

서버가 실행되면 `http://localhost:8080/swagger-ui.html`에서 API 문서를 확인할 수 있습니다.

### 테스트
```bash
./gradlew test
```

통합 테스트는 Testcontainers로 MySQL 컨테이너를 자동으로 띄우므로 Docker가 실행 중이어야 합니다.

### 성능 테스트
1. 별도 DB(`booklog_perf`)를 만들고 서버를 한 번 실행해 테이블을 생성합니다.
2. `perf/seed-data.sql`로 테스트 데이터를 넣습니다.
3. 서버를 `booklog_perf`에 연결해 실행한 뒤 k6로 측정합니다.

```bash
k6 run -e BOOK_ID=1 perf/records-of-book.js
k6 run perf/recruiting-groups.js
```

<br>

## 앞으로 할 일

- [x] GitHub Actions CI (푸시 시 전체 테스트 자동 실행)
- [x] 목록 조회 페이징과 성능 측정·개선
- [x] 외부 API 호출을 트랜잭션 밖으로 분리
- [ ] Oracle Cloud(OCI) 배포 및 자동 배포(CD)
- [ ] 내 기록 목록·서재 목록 페이징
- [ ] 모임 탈퇴 기능
- [ ] 확장 기능: 네이버 로그인, 리뷰 좋아요, 월별 독서 통계