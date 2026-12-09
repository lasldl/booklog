# BookLog (북로그)

![CI](https://github.com/lasldl/booklog/actions/workflows/ci.yml/badge.svg)
책을 검색해 내 서재에 담고 독서 기록을 남기며, 같은 책을 읽는 사람들과 독서모임을 만드는 서비스입니다.

- 개발 인원: 1명 (백엔드)
- 개발 기간: 2026.11 ~ 진행 중

<br>

## 목차

1. [주요 기능](#주요-기능)
2. [기술 스택](#기술-스택)
3. [ERD](#erd)
4. [API](#api)
5. [인가 정책](#인가-정책)
6. [주요 설계 결정](#주요-설계-결정)
7. [트러블슈팅](#트러블슈팅)
8. [실행 방법](#실행-방법)
9. [앞으로 할 일](#앞으로-할-일)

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
| Test | JUnit 5, Mockito, AssertJ, Testcontainers 2.0 |
| Infra | Docker, Docker Compose |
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

- `shelf_item (member_id, book_id)`, `group_application (group_id, member_id)`에 유니크 제약을 걸어 중복 담기와 중복 신청을 DB 수준에서도 막습니다.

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
| 기록 | GET | `/books/{bookId}/records` | 누구나 (공개 기록만) |
| 기록 | PATCH, DELETE | `/records/{id}` | 본인 |
| 모임 | POST | `/groups` | 로그인 |
| 모임 | GET | `/groups?bookId=&status=`, `/groups/{id}` | 누구나 |
| 모임 | PATCH | `/groups/{id}/close` | 모임장 |
| 신청 | POST | `/groups/{id}/applications` | 로그인 |
| 신청 | DELETE | `/groups/{id}/applications/me` | 본인 (대기 중일 때) |
| 신청 | GET | `/groups/{id}/applications?status=` | 모임장 |
| 신청 | POST | `/groups/{id}/applications/{applicationId}/approve`, `.../reject` | 모임장 |

상태 코드: 생성 201, 삭제 204, 인증 실패 401, 권한 없음 403, 없음 404, 중복·정원 초과 등 상태 충돌 409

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

### 2. 설정값이 비어 있어도 서버가 정상 실행되는 문제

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
        @NotBlank String restKey
) {
}
```

이후 JWT 설정에도 같은 방식을 적용했고(`@Size(min = 32)`로 서명 키 길이까지 검증), 실제로 환경 변수 이름 오타(`JWT_SECERT`)를 서버 시작 시점에 바로 발견할 수 있었습니다.

<br>

### 3. 기록 내용 컬럼이 `tinytext`로 생성된 문제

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

### 4. 목록 조회 시 N+1 문제 방지

서재 목록, 기록 목록, 모임 목록은 각 항목마다 책·회원 정보를 함께 보여줍니다. 연관관계를 지연 로딩(`LAZY`)으로 두었기 때문에, 그대로 조회하면 항목 수만큼 추가 쿼리가 발생합니다.

`@EntityGraph`와 `join fetch`로 필요한 연관 데이터를 한 번에 조회하도록 했고, 서재 목록 조회 시 `shelf_item`과 `book`을 join한 **쿼리 1번**만 실행되는 것을 SQL 로그로 확인했습니다.

```java
@EntityGraph(attributePaths = "book")
List<ShelfItem> findByMemberIdOrderByUpdatedAtDesc(Long memberId);
```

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

<br>

## 앞으로 할 일

- [ ] Oracle Cloud(OCI) 배포 및 GitHub Actions CI/CD 구성
- [ ] 목록 조회 페이징과 조회 성능 측정·개선
- [ ] 외부 API 호출을 트랜잭션 밖으로 분리
- [ ] 모임 탈퇴 기능
- [ ] 확장 기능: 네이버 로그인, 리뷰 좋아요, 월별 독서 통계