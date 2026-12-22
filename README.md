# BookLog (북로그)

![CI](https://github.com/lasldl/booklog/actions/workflows/ci.yml/badge.svg)

책을 검색해 내 서재에 담고 독서 기록을 남기며, 같은 책을 읽는 사람들과 독서모임을 만들어 게시판에서 이야기를 나누는 서비스입니다. 다른 사람의 리뷰에 좋아요를 누르고, 한 해 동안의 독서 통계를 볼 수 있습니다.

- 개발 인원: 1명 (백엔드 + 프론트엔드)
- 개발 기간: 2026.11 ~ 진행 중
- 이 저장소: 백엔드 API (Spring Boot)
- 프론트엔드: [lasldl/booklog-web](https://github.com/lasldl/booklog-web) (React)

<br>

## 핵심 성과

- **동시성**: 독서모임 동시 승인 시 정원이 초과되는 문제를 동시성 테스트로 재현하고, 비관적 락·낙관적 락·조건부 UPDATE를 같은 테스트로 비교해 비관적 락으로 해결. 이후 추가한 탈퇴·추방·해산도 같은 락으로 처리. 리뷰 좋아요는 `INSERT IGNORE` + 유니크 제약 + 원자적 UPDATE로 중복과 갱신 손실을 막고, 동시성 테스트(20명 동시 → 20, 같은 사람 10번 → 1)로 검증
- **성능**: 목록 API에 페이징과 복합 인덱스를 적용해 공개 기록 목록의 평균 응답 시간을 **157.68ms → 2.60ms**, 처리량을 **63.1 → 3,791.8 req/s**로 개선 (k6, 로컬 측정)
- **안정성**: 외부 API(카카오, 네이버)에 타임아웃과 장애 응답 변환을 적용하고, 외부 호출을 트랜잭션 밖으로 분리해 DB 커넥션 점유를 방지
- **보안**: refresh token을 무작위 값으로 발급해 해시로만 저장하고 재발급마다 교체(rotation). 비공개 데이터는 존재 여부도 드러나지 않도록 404로 응답하고, 모임 게시판은 모든 조회에 모임 ID를 함께 걸어 다른 모임의 글에 접근하는 경로(IDOR)를 차단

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
| 회원 | 회원가입, 로그인, **네이버 로그인**(처음 로그인하면 자동 가입), JWT access token + refresh token 발급, 토큰 재발급(rotation), 로그아웃 |
| 책 | 카카오 책 검색 API로 검색(13자리 ISBN이 있는 책만 제공), 검색 결과에서 서재에 담지 않고 바로 책 상세 보기, 저장된 책 정보 조회 |
| 서재 | ISBN으로 책 담기, 독서 상태(읽을 책 / 읽는 중 / 완독) 관리, 시작일·완독일 자동 기록, 상태별 목록 페이징 |
| 기록·리뷰 | 서재에 담은 책에 기록 작성, 별점이 있으면 리뷰로 취급, 공개/비공개 설정, 책별 공개 기록 목록(최신순·좋아요순) |
| 좋아요 | 다른 사람의 공개 기록에 좋아요·취소, 화면에 보이는 기록들의 내 좋아요 여부를 한 번에 조회 |
| 독서 통계 | 연도별 완독 수·기록 수 요약, 월별 완독 수, 별점 분포 |
| 독서모임 | 서재의 책으로 모임 생성(생성자가 모임장), 참가 신청·취소, 승인·거절, 정원이 차면 자동 마감, 내 모임 목록 |
| 모임 관리 | 멤버 탈퇴, 모임장의 멤버 내보내기(추방), 모집 다시 열기, 모임 해산 |
| 모임 게시판 | 참여 멤버 전용 글·댓글, 말머리(공지·소개·토론·자유)와 말머리별 목록, 목록에서 본문 미리보기, 공지 고정, 작성자·모임장 삭제 |

<br>

## 기술 스택

| 영역 | 기술 |
| --- | --- |
| Language / Framework | Java 21, Spring Boot 4.2 |
| Data | Spring Data JPA (Hibernate 7), MySQL 8.4 |
| Security | Spring Security, JWT (jjwt 0.13) |
| External API | 카카오 책 검색 API, 네이버 로그인 API (OAuth 2.0) — `RestClient` |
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
    member ||--o{ record_like : "누른다"
    member ||--o{ reading_group : "모임장"
    member ||--o{ group_application : "신청한다"
    member ||--o{ refresh_token : "보유한다"
    member ||--o{ group_post : "작성한다"
    member ||--o{ post_comment : "작성한다"
    book ||--o{ shelf_item : ""
    book ||--o{ reading_record : ""
    book ||--o{ reading_group : "대상 책"
    reading_record ||--o{ record_like : ""
    reading_group ||--o{ group_application : ""
    reading_group ||--o{ group_post : ""
    group_post ||--o{ post_comment : ""

    member {
        bigint id PK
        varchar login_id UK "아이디 회원만"
        varchar password "아이디 회원만"
        varchar nickname
        varchar provider "LOCAL, NAVER"
        varchar provider_id "네이버 회원 고유 id"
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
        varchar status "WANT_TO_READ, READING, FINISHED"
        date started_at
        date finished_at
    }
    reading_record {
        bigint id PK
        bigint member_id FK
        bigint book_id FK
        text content
        int rating "null이면 일반 기록"
        varchar visibility "PUBLIC, PRIVATE"
        int like_count
    }
    record_like {
        bigint id PK
        bigint record_id FK
        bigint member_id FK
        datetime created_at
    }
    reading_group {
        bigint id PK
        bigint leader_id FK
        bigint book_id FK
        int capacity
        int current_count
        varchar status "RECRUITING, CLOSED"
    }
    group_application {
        bigint id PK
        bigint group_id FK
        bigint member_id FK
        varchar status "PENDING, APPROVED, REJECTED, LEFT, KICKED"
    }
    group_post {
        bigint id PK
        bigint group_id FK
        bigint author_id FK
        varchar category "NOTICE, INTRO, DISCUSSION, FREE"
        varchar title
        text content
        boolean pinned "공지만 고정 가능"
    }
    post_comment {
        bigint id PK
        bigint post_id FK
        bigint author_id FK
        varchar content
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
| `member` | UNIQUE `(provider, provider_id)` | 같은 네이버 계정으로 회원이 두 번 만들어지는 것 방지 |
| `shelf_item` | UNIQUE `(member_id, book_id)` | 같은 책 중복 담기 방지 |
| `group_application` | UNIQUE `(group_id, member_id)` | 같은 모임 중복 신청 방지 (탈퇴 후 재신청도 같은 행을 재사용) |
| `record_like` | UNIQUE `(record_id, member_id)` | 같은 기록에 한 사람이 좋아요를 두 번 누르는 것 방지 |
| `reading_record` | INDEX `(book_id, visibility, created_at)` | 책별 공개 기록 최신순 조회 |
| `reading_record` | INDEX `(book_id, visibility, like_count, created_at)` | 책별 공개 기록 좋아요순 조회 |
| `reading_group` | INDEX `(status, created_at)` | 모집 상태별 모임 최신순 조회 |
| `group_post` | INDEX `(group_id, pinned, created_at)` | 모임 게시판 고정 글 우선 + 최신순 조회 |

상태 컬럼은 모두 `VARCHAR`로 저장합니다. 이유는 [트러블슈팅 8](#8-상태-값을-추가하자-로컬-서버에서만-500-오류)에 정리했습니다.

<br>

## API

모든 API는 `/api/v1` 아래에 있으며, 오류 응답은 `{"code": "...", "message": "..."}` 형식으로 통일했습니다.

| 도메인 | 메서드 | 경로 | 권한 |
| --- | --- | --- | --- |
| 인증 | POST | `/auth/signup`, `/auth/login`, `/auth/token/refresh`, `/auth/logout` | 없음 |
| 인증 | GET | `/auth/naver/authorize-url?state=` (네이버 로그인 주소) | 없음 |
| 인증 | POST | `/auth/naver/login` (code → 우리 서비스 토큰) | 없음 |
| 회원 | GET | `/members/me` | 로그인 |
| 책 | GET | `/books/search?query=&page=&size=` | 로그인 |
| 책 | POST | `/books` (ISBN으로 책을 확보하고 책 정보 반환) | 로그인 |
| 책 | GET | `/books/{id}` | 누구나 |
| 서재 | POST | `/shelf` | 로그인 |
| 서재 | GET | `/shelf?status=&page=&size=` | 로그인 |
| 서재 | GET | `/shelf/books` (담긴 책 id·ISBN·제목만) | 로그인 |
| 서재 | PATCH, DELETE | `/shelf/{id}/status`, `/shelf/{id}` | 본인 |
| 기록 | POST | `/records` | 로그인 (서재에 담은 책만) |
| 기록 | GET | `/records/{id}` | 공개는 누구나, 비공개는 본인 |
| 기록 | GET | `/members/me/records?visibility=&page=&size=` | 로그인 |
| 기록 | GET | `/books/{bookId}/records?sort=LATEST\|LIKES&page=&size=` | 누구나 (공개 기록만) |
| 기록 | PATCH, DELETE | `/records/{id}` | 본인 |
| 좋아요 | POST, DELETE | `/records/{id}/likes` | 로그인 (공개 기록, 본인 기록 제외) |
| 좋아요 | GET | `/members/me/likes?recordIds=` (최대 50개) | 로그인 |
| 통계 | GET | `/members/me/stats?year=` | 로그인 |
| 모임 | POST | `/groups` | 로그인 (서재에 담은 책만) |
| 모임 | GET | `/groups?bookId=&status=&page=&size=`, `/groups/{id}` | 누구나 |
| 모임 | GET | `/groups/{id}/membership` (모임장 여부, 내 신청 상태) | 로그인 |
| 모임 | GET | `/members/me/groups?page=&size=` | 로그인 |
| 모임 | PATCH | `/groups/{id}/close`, `/groups/{id}/reopen` | 모임장 |
| 모임 | DELETE | `/groups/{id}` (해산) | 모임장 |
| 신청 | POST | `/groups/{id}/applications` | 로그인 |
| 신청 | DELETE | `/groups/{id}/applications/me` | 본인 (대기 중일 때) |
| 신청 | GET | `/groups/{id}/applications?status=` | 모임장 |
| 신청 | POST | `/groups/{id}/applications/{applicationId}/approve`, `.../reject`, `.../kick` | 모임장 |
| 멤버 | DELETE | `/groups/{id}/members/me` (탈퇴) | 참여 멤버 (모임장 제외) |
| 게시판 | GET | `/groups/{id}/posts?category=&page=&size=` | 참여 멤버 |
| 게시판 | POST | `/groups/{id}/posts` | 참여 멤버 (공지 말머리는 모임장만) |
| 게시판 | GET | `/groups/{id}/posts/{postId}` | 참여 멤버 |
| 게시판 | PATCH | `/groups/{id}/posts/{postId}` | 작성자 |
| 게시판 | DELETE | `/groups/{id}/posts/{postId}` | 작성자, 모임장 |
| 게시판 | PATCH | `/groups/{id}/posts/{postId}/pin` | 모임장 (공지만) |
| 댓글 | POST | `/groups/{id}/posts/{postId}/comments` | 참여 멤버 |
| 댓글 | DELETE | `/groups/{id}/posts/{postId}/comments/{commentId}` | 작성자, 모임장 |

- 상태 코드: 생성 201, 삭제 204, 잘못된 요청 400, 인증 실패 401, 권한 없음 403, 없음 404, 중복·정원 초과·공지가 아닌 글 고정 등 상태 충돌 409, 외부 API 장애 503
- 페이징: `page`는 1부터 시작, `size`는 기본 20·최대 50이며, 응답은 `{"content": [...], "page": 1, "size": 20, "hasNext": true}` 형식입니다.

<br>

## 인가 정책

| 대상 | 조회 | 수정 | 삭제 | 권한이 없을 때 |
| --- | --- | --- | --- | --- |
| 서재 | 본인 | 본인 | 본인 | **404** |
| 공개 기록 | 누구나 (비로그인 포함) | 본인 | 본인 | 수정·삭제 시 **404** |
| 비공개 기록 | 본인 | 본인 | 본인 | **404** |
| 좋아요 | - | 공개 기록에만, 본인 기록 제외 | 누른 사람 | 비공개면 **404**, 본인 기록이면 **403** |
| 독서 통계 | 본인 | - | - | (내 것만 조회하는 API) |
| 독서모임 | 누구나 (비로그인 포함) | 모임장 | 모임장 (해산) | **403** |
| 모임 게시판 글·댓글 | 참여 멤버 | 작성자 (글만) | 작성자, 모임장 | **403** |

- **서재와 기록은 404, 모임은 403으로 응답합니다.** 남의 비공개 기록에 403을 주면 "그 번호의 기록이 존재한다"는 정보가 드러납니다. 그래서 숨겨야 할 데이터는 "없음"과 구분할 수 없도록 404를 사용했습니다. 반면 모임은 누구나 볼 수 있는 공개 정보라 숨길 이유가 없어, 권한 부족을 그대로 알려주는 403을 사용했습니다. 좋아요도 같은 기준으로, 비공개 기록에는 404, 공개된 본인 기록에는 403을 줍니다.
- **게시판은 "참여 중(APPROVED)"인 멤버만 이용할 수 있습니다.** 모임장도 모임을 만들 때 승인된 신청으로 저장되므로 같은 검사 하나로 처리합니다. 탈퇴(`LEFT`)하거나 내보내진(`KICKED`) 사람은 그 즉시 게시판에 접근할 수 없습니다.
- **공지 말머리는 모임장만 쓸 수 있고, 고정은 공지만 할 수 있습니다.** 글을 공지에서 다른 말머리로 바꾸면 고정도 자동으로 풀립니다.
- **다른 모임의 글에 접근하는 경로를 막았습니다(IDOR).** 글은 항상 `findByIdAndGroupId(postId, groupId)`로, 댓글은 `findByIdAndPostId`로 조회합니다. A 모임 멤버가 주소의 모임 ID는 자기 모임으로, 글 ID는 B 모임의 글로 넣어도 404가 됩니다.
- **Security와 서비스의 역할을 나눴습니다.** Security는 "이 주소에 로그인이 필요한가"만 판단하고, "이 데이터를 볼 수 있는가"는 서비스가 판단합니다. 예를 들어 `GET /records/{id}`는 Security에서 공개로 열어 두고, 비공개 기록은 엔티티의 `isVisibleTo()`가 걸러냅니다.
- **본인 확인 통로를 하나로 모았습니다.** `findByIdAndMemberId`처럼 "이 ID이면서 내 것인 데이터"만 조회하는 메서드를 거치게 해서, 기능을 추가할 때 권한 확인을 빠뜨릴 여지를 줄였습니다.
- 회원 ID는 항상 JWT에서 꺼낸 값(`@AuthenticationPrincipal`)만 사용하며, 요청 본문이나 경로로 받지 않습니다.

<br>

## 주요 설계 결정

### 책 정보는 ISBN만 받고 서버가 다시 조회
서재에 담을 때 클라이언트는 ISBN만 보냅니다. 제목, 저자 같은 정보를 클라이언트에게 받으면 잘못된 책 정보가 저장될 수 있어서, 서버가 ISBN으로 카카오 API를 다시 조회해 저장합니다. 이미 저장된 책은 DB에서 바로 가져와 외부 API 호출을 줄입니다.

검색 결과에서 서재에 담지 않고 책 상세로 가는 기능(`POST /books`)도 같은 방식입니다. 책 상세 화면은 우리 DB의 책 ID가 필요하므로, ISBN을 받아 서재 담기와 같은 "책 확보" 로직(`getOrCreate`)으로 책을 저장하거나 찾은 뒤 책 정보를 돌려줍니다. 서재에는 아무것도 담지 않습니다.

### refresh token은 무작위 값 + 해시 저장 + rotation
- JWT는 한 번 발급하면 만료 전까지 취소할 수 없어서, refresh token은 32바이트 무작위 값으로 만들고 DB에 저장해 로그아웃 시 즉시 무효화합니다.
- DB에는 원문이 아닌 SHA-256 해시만 저장해, DB가 유출되어도 저장된 값으로 토큰을 사용할 수 없습니다.
- 재발급할 때마다 기존 토큰을 삭제하고 새 토큰을 발급해, 한 번 사용한 refresh token은 다시 쓸 수 없습니다.

### 로그인 실패 원인을 구분하지 않음
"없는 아이디"와 "틀린 비밀번호"를 같은 메시지로 응답해, 응답만으로 가입된 아이디를 알아낼 수 없게 했습니다.

### 네이버 로그인: 우리 서비스의 토큰으로 바꿔서 발급
```
프론트: state 생성·저장 → GET /auth/naver/authorize-url → 네이버 로그인·동의
     → 콜백(code, state) → state 일치 확인 → POST /auth/naver/login
서버: code → 네이버 access token → 프로필(id, 별명) → 회원 찾기/만들기 → 우리 JWT 발급
```
- **네이버 토큰은 프로필을 한 번 조회하는 데만 쓰고, 로그인 뒤에는 우리 JWT를 씁니다.** 그래서 네이버 회원도 아이디 회원과 같은 인증·재발급·로그아웃 흐름을 그대로 사용합니다.
- **회원은 테이블 하나에 `provider`, `provider_id` 컬럼을 두어 구분했습니다.** 한 회원에 여러 소셜 계정을 연결하는 기능은 없으므로 별도 테이블 대신 컬럼 두 개로 충분하다고 판단했습니다. 네이버 회원은 `login_id`, `password`가 없습니다(null).
- **네이버 API를 두 번 호출하는 동안 트랜잭션을 열지 않습니다.** 책 확보와 같은 이유로 DB 커넥션을 붙잡지 않기 위해서입니다.
- **같은 계정의 첫 로그인이 동시에 들어와도 회원은 하나만 생깁니다.** `(provider, provider_id)` 유니크 제약에 걸리면 먼저 만들어진 회원을 다시 조회합니다.
- 받는 정보는 별명 하나뿐이고, 별명이 없으면 `독자1234` 같은 닉네임을 만듭니다.
- 로그인 CSRF를 막는 `state` 검증은 프론트엔드가 맡습니다. 로그인을 시작한 탭에서 만든 값과 콜백으로 돌아온 값이 같을 때만 서버에 요청합니다.

### 리뷰 좋아요: 개수 컬럼 + 원자적 UPDATE
- 좋아요순 정렬과 목록 표시를 위해 기록마다 `like_count` 컬럼을 두었습니다. 목록마다 `count`를 세면 정렬에 인덱스를 쓸 수 없기 때문입니다.
- 개수는 엔티티 값을 읽어 더하지 않고 `UPDATE ... SET like_count = like_count + 1`로 **DB에서 바로 증가**시켜 갱신 손실을 막습니다.
- 중복 좋아요는 `(record_id, member_id)` 유니크 제약과 `INSERT IGNORE`로 막습니다. 이미 눌렀으면 0행이 반영되어 개수를 올리지 않고, 예외가 나지 않으므로 트랜잭션이 롤백 전용 상태가 되지 않습니다. 같은 요청을 여러 번 보내도 결과가 같습니다(멱등).
- **처리를 시작할 때 기록 행에 배타 락(`FOR UPDATE`)을 먼저 잡습니다.** 좋아요 INSERT는 외래 키 검사 때문에 부모인 기록 행에 공유 락을 잡습니다. 락 없이 시작하면 동시 요청들이 서로 공유 락을 쥔 채 개수 UPDATE(배타 락)를 기다리는 교착 상태가 생길 수 있어, 순서를 처음부터 하나로 맞췄습니다.
- 기록 엔티티에 `@DynamicUpdate`를 붙였습니다. 기록 내용을 수정할 때 Hibernate가 모든 컬럼을 UPDATE하면, 그 사이에 늘어난 좋아요 수를 예전 값으로 덮어쓰게 됩니다. 바뀐 컬럼만 UPDATE하도록 해 이 문제를 막았습니다.
- 기록을 삭제할 때는 좋아요를 먼저 일괄 삭제합니다.

### 목록 페이징과 "확인용" 가벼운 목록을 나눔
- 내 서재·내 기록·내 모임 목록도 공개 목록과 같은 `Slice` 페이징(`id` 보조 정렬 포함)을 적용했습니다.
- 그런데 화면에는 "이 책이 내 서재에 있는가"를 확인하거나, 모임을 만들 때 "내 서재의 책"을 고르는 기능도 있습니다. 이를 위해 페이징 목록 전체를 반복해서 받지 않도록, **책 id·ISBN·제목만 담은 가벼운 목록**(`GET /shelf/books`, DTO 프로젝션)을 따로 만들었습니다.
- 모임 상세에서 "내가 모임장인지, 신청 상태가 무엇인지"도 내 모임 목록을 뒤지지 않고 `GET /groups/{id}/membership`으로 한 번에 확인합니다.

### 독서 통계는 집계 쿼리 + 서버에서 빈 달 채우기
- 월별 완독 수, 별점 분포, 기록 수를 각각 `group by`·`count` 쿼리로 가져옵니다. 데이터를 엔티티로 다 불러와 자바에서 세지 않습니다.
- 연도 조건은 `year(finished_at) = ?`가 아니라 **`finished_at >= 1월 1일 and finished_at < 다음 해 1월 1일`** 범위 조건으로 걸었습니다. 컬럼에 함수를 씌우면 인덱스를 쓸 수 없기 때문입니다.
- 0인 달과 0인 별점은 서버에서 채워 항상 12개월, 5단계를 돌려줍니다. 프론트엔드는 받은 그대로 그리기만 하면 됩니다.
- "읽는 중", "읽을 책"은 연도와 관계없는 현재 값이고, 연도 선택 목록은 데이터가 있는 해만 돌려줍니다.

### 상태 규칙은 엔티티 안에
독서 상태에 따른 날짜 기록(`ShelfItem.changeStatus`), 정원 확인과 자동 마감(`ReadingGroup.increaseCount`), 신청 상태 전환(`GroupApplication.approve`, `leave`, `kick`, `reapply`), 공지만 고정 가능(`GroupPost.changePinned`) 같은 규칙을 엔티티 안에 두었습니다. 상태만 따로 바꾸는 방법이 없어 규칙이 항상 함께 적용되고, DB 없이 순수 단위 테스트로 검증할 수 있습니다.

### 탈퇴·추방은 기록을 지우지 않고 상태로 남김
- 탈퇴는 `LEFT`, 추방은 `KICKED` 상태로 남깁니다. 기록이 남아야 "추방된 사람은 다시 신청할 수 없다"는 규칙을 걸 수 있기 때문입니다.
- 탈퇴한 사람이 다시 신청하면 새 행을 만들지 않고 기존 행을 `PENDING`으로 되돌립니다. `(group_id, member_id)` 유니크 제약이 있어 같은 모임에 신청 행은 하나뿐이고, "삭제 후 다시 삽입"은 Hibernate가 한 트랜잭션 안에서 INSERT를 DELETE보다 먼저 실행해 제약에 걸리기 때문입니다.
- 인원이 줄어도 모집 상태는 자동으로 바꾸지 않습니다. 정원 마감과 수동 마감을 구분하지 않아도 되도록, 다시 받으려면 모임장이 "모집 다시 열기"를 하도록 했습니다.
- 모임장은 탈퇴하거나 내보내질 수 없고, 모임을 끝내려면 해산합니다.

### 인원 수가 바뀌는 작업은 모두 같은 락으로
승인(+1), 탈퇴(-1), 추방(-1), 해산은 모두 `findByIdForUpdate`로 같은 모임 행에 비관적 락을 잡고 처리합니다. 승인과 탈퇴가 동시에 들어와도 한쪽 변경이 사라지지 않습니다. 동시 승인 문제를 해결할 때 만든 구조를 그대로 재사용했습니다.

### 모임 해산은 외래 키 반대 순서로 일괄 삭제
댓글 → 글 → 신청 → 모임 순서로 지웁니다. 각 단계는 `@Modifying` JPQL로 **DELETE 쿼리 한 번**에 처리해, 데이터 수만큼 조회하고 한 건씩 지우는 방식을 피했습니다.

### 게시판 목록은 쿼리 한 번 (DTO 프로젝션)
목록에는 글마다 말머리, 본문 미리보기, 댓글 수가 필요합니다. 이를 쿼리 하나로 가져와 `select new ...PostSummaryResponse(...)`로 바로 응답 DTO를 만듭니다.

```java
select new ...PostSummaryResponse(
    p.id, p.category, p.title,
    substring(p.content, 1, 200),                                  // 미리보기만 잘라서
    a.nickname, p.pinned,
    (select count(c.id) from PostComment c where c.post = p),      // 글마다 댓글 수
    p.createdAt)
from GroupPost p join p.author a
where p.group.id = :groupId
  and (:category is null or p.category = :category)                // 말머리 필터(선택)
order by p.pinned desc, p.createdAt desc, p.id desc
```

- 글마다 `count` 쿼리를 따로 보내는 N+1을 피했습니다.
- 처음에는 댓글을 `left join`하고 `group by`로 셌는데, 미리보기를 추가하면서 `group by` 대상에 본문 식까지 넣어야 했습니다. 그래서 select 안의 서브쿼리로 바꿔 `group by` 없이 글 한 줄당 한 번 세도록 했습니다.
- 본문 전체(`TEXT`)가 아니라 앞 200자만 읽습니다.

### 화면의 버튼 권한은 서버가 계산
글·댓글 상세 응답에 `editable`, `deletable`, `canWriteNotice`를 함께 보냅니다. 프론트엔드가 작성자·모임장 규칙을 다시 구현하지 않고 버튼 표시만 결정하도록 해, 규칙이 한 곳(서버)에만 있게 했습니다. 좋아요 버튼도 기록 응답의 `writerId`로 본인 기록인지 판단합니다. 실제 요청은 서버가 다시 검사합니다.

### 필수 설정은 시작 단계에서 검증
카카오 API 키, 네이버 Client ID·Secret, JWT 서명 키 같은 필수 설정을 `@Validated` 설정 클래스로 관리합니다. 값이 비어 있거나 서명 키가 32자보다 짧으면 요청 시점이 아니라 **서버 시작 단계에서** 실패합니다.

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
3. **이후 기능에 그대로 재사용할 수 있었습니다.** 탈퇴·추방(인원 감소)과 해산을 추가할 때도 같은 락 조회 메서드만 쓰면 됐습니다.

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

> 같은 "개수 증가" 문제지만 리뷰 좋아요는 다른 방법을 골랐습니다. 좋아요는 정원 같은 상한이 없어 "확인 후 증가"가 필요 없으므로, 유니크 제약 + `INSERT IGNORE` + 원자적 UPDATE로 처리했습니다. ([주요 설계 결정](#리뷰-좋아요-개수-컬럼--원자적-update) 참고)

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

이후 기능을 추가할 때도 같은 원칙으로 인덱스를 함께 설계했습니다. 모임 게시판 목록은 `(group_id, pinned, created_at)`, 좋아요순 기록 목록은 `(book_id, visibility, like_count, created_at)`입니다.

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

나중에 추가한 네이버 로그인 API 호출에도 같은 타임아웃과 오류 변환을 적용했습니다. 네이버 토큰 API는 실패해도 **HTTP 200 응답 본문에 `error`를 담아** 보내기 때문에, 상태 코드가 아니라 `access_token`이 있는지로 성공 여부를 판단합니다.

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

이 구조는 이후 기능에 그대로 재사용했습니다. 검색 결과에서 책 상세로 갈 때(`POST /books`)는 같은 책 확보 로직을 쓰고, 네이버 로그인의 "회원 찾기/만들기"도 같은 방식(트랜잭션 밖 외부 호출 + 유니크 제약 위반 시 다시 조회)으로 만들었습니다.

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

이후 JWT와 네이버 설정에도 같은 방식을 적용했고(`@Size(min = 32)`로 서명 키 길이까지 검증), 실제로 환경 변수 이름 오타(`JWT_SECERT`)를 서버 시작 시점에 바로 발견할 수 있었습니다.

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

서재 목록, 기록 목록, 모임 목록, 내 모임 목록은 각 항목마다 책·회원 정보를 함께 보여줍니다. 연관관계를 지연 로딩(`LAZY`)으로 두었기 때문에, 그대로 조회하면 항목 수만큼 추가 쿼리가 발생합니다.

`@EntityGraph`와 `join fetch`로 필요한 연관 데이터를 한 번에 조회하도록 했고, 서재 목록 조회 시 `shelf_item`과 `book`을 join한 **쿼리 1번**만 실행되는 것을 SQL 로그로 확인했습니다. 내 모임 목록은 신청 → 모임 → 모임장·책을 `join fetch` 세 번으로 한 쿼리에 가져오고, 게시판 목록은 댓글 수까지 서브쿼리로 한 쿼리에 가져옵니다. 화면에 보이는 기록들의 내 좋아요 여부도 기록마다 묻지 않고 `in` 조건 한 번(`GET /members/me/likes?recordIds=`)으로 가져옵니다.

```java
@EntityGraph(attributePaths = "book")
Slice<ShelfItem> findByMemberIdOrderByUpdatedAtDescIdDesc(Long memberId, Pageable pageable);
```

<br>

### 8. 상태 값을 추가하자 로컬 서버에서만 500 오류

#### 문제
모임 탈퇴·추방 기능을 위해 신청 상태(`ApplicationStatus`)에 `LEFT`, `KICKED`를 추가했습니다. 도메인 테스트와 Testcontainers 통합 테스트는 모두 통과했는데, 로컬 서버에서 탈퇴 API를 호출하면 500이 발생했습니다.

```
Caused by: java.sql.SQLException: Data truncated for column 'status' at row 1
[update group_application set ... status=? where id=?]
```

#### 원인
- Hibernate 6부터 `@Enumerated(EnumType.STRING)` 필드를 MySQL에서 `VARCHAR`가 아닌 **MySQL `ENUM` 타입 컬럼**으로 생성합니다. 로컬 DB의 `status` 컬럼은 `enum('PENDING','APPROVED','REJECTED')`로 만들어져 있었습니다.
- `ddl-auto: update`는 **이미 있는 컬럼의 타입을 바꾸지 않기** 때문에, 자바 enum에 값을 추가해도 DB 컬럼은 예전 값 3개만 허용했습니다.
- 테스트는 매번 빈 DB에 테이블을 새로 만들기 때문에 새 값이 포함된 컬럼이 생겨 통과했고, 오래된 로컬 DB에서만 문제가 드러났습니다.

실패가 커밋 단계에서 발생해 같은 트랜잭션의 인원 감소(`current_count - 1`)도 함께 롤백됐고, 데이터 불일치는 생기지 않았습니다.

#### 해결
모든 enum 필드에 `VARCHAR`로 저장하라고 명시하고, 기존 컬럼은 직접 변경했습니다.

```java
@Enumerated(EnumType.STRING)
@JdbcTypeCode(SqlTypes.VARCHAR)
@Column(nullable = false, length = 20)
private ApplicationStatus status;
```

```sql
ALTER TABLE group_application MODIFY COLUMN status VARCHAR(20) NOT NULL;
```

이제 상태 값을 추가해도 DB를 고칠 필요가 없습니다. 이후 추가한 게시글 말머리(`category`), 회원 가입 경로(`provider`)도 처음부터 같은 방식으로 만들었습니다.

다만 그 뒤로도 `NOT NULL` 해제, 컬럼 추가처럼 `ddl-auto: update`가 처리하지 못하는 변경이 생길 때마다 로컬 DB에 `ALTER`를 직접 실행해야 했습니다. 테이블 구조 변경을 `ddl-auto`에 맡기면 운영 DB에서 같은 문제가 생길 수 있어, 배포 전에 Flyway로 마이그레이션을 관리할 계획입니다.

<br>

### 9. 공개 경로 규칙이 로그인 전용 API까지 열 수 있었던 문제

#### 문제
비로그인 사용자도 책 정보를 볼 수 있도록 `GET /books/{id}`를 추가하면서, Security 설정에 `GET /api/v1/books/*`를 공개로 등록하려 했습니다. 그런데 `*`는 경로 한 칸을 뜻하므로 이 패턴은 `/books/1`뿐 아니라 **`/books/search`에도 일치**합니다. 그대로 두면 로그인하지 않은 사용자도 책 검색을 호출할 수 있어, 카카오 API 호출량이 외부에 열리게 됩니다.

#### 해결
Spring Security는 **위에서부터 처음 일치한 규칙 하나만** 적용합니다. 검색을 로그인 전용으로 지정하는 규칙을 공개 규칙보다 먼저 두고, 순서가 중요하다는 주석을 남겼습니다.

```java
// 책 검색은 카카오 API 호출량이 걸려 있으므로 로그인 사용자만 허용한다.
// 아래 "/api/v1/books/*" 공개 규칙보다 반드시 먼저 와야 한다.
.requestMatchers(HttpMethod.GET, "/api/v1/books/search").authenticated()
.requestMatchers(HttpMethod.GET, "/api/v1/books/*", "/api/v1/books/*/records", ...).permitAll()
```

토큰 없이 `/books/search`를 호출하면 401, `/books/{id}`는 200이 나오는 것을 확인했습니다. 반대로 같은 규칙 덕분에 `/groups/{id}/posts`(두 칸)는 `/groups/*` 공개 규칙에 걸리지 않아 게시판은 자동으로 로그인이 필요합니다. 검색 결과에서 책 상세로 가는 `POST /books`도 카카오 API를 부를 수 있어, 공개 규칙(GET)에 넣지 않고 로그인 전용으로 두었습니다.

<br>

## 테스트

| 종류 | 대상 | 방식 |
| --- | --- | --- |
| 도메인 단위 테스트 | 독서 상태별 날짜 기록, 정원·마감·모집 재개 규칙, 신청 상태 전환(승인·거절·탈퇴·추방·재신청), 기록 공개 범위, 게시글 수정·고정(공지만 고정) | 순수 Java (DB 없음) |
| 서비스 단위 테스트 | 책 조회·저장, refresh token 발급·재발급 | Mockito |
| 외부 API 테스트 | 카카오 정상 응답, 서버 오류, 인증 실패, 타임아웃, 빈 응답 | MockRestServiceServer |
| 통합 테스트 | 독서 통계(월별 완독, 요약, 별점 분포, 연도 선택), 네이버 로그인(첫 로그인 가입, 재로그인 시 같은 회원, 기본 닉네임, 닉네임 길이) | Testcontainers (MySQL), 네이버 클라이언트는 `@MockitoBean` |
| 동시성 테스트 | 동시 승인 정원 초과, 같은 신청 중복 승인, 같은 책 동시 첫 등록, 트랜잭션 밖 외부 호출, 좋아요 동시 요청(서로 다른 20명 → 20, 같은 사람 10번 → 1) | Testcontainers (MySQL) |
| API 시나리오 | 모임 신청·승인·탈퇴·추방·해산, 게시판 권한(비멤버 403, 다른 모임 글 404, 공지 말머리), 좋아요, 내 목록 페이징, 검색 결과 → 책 상세, 통계 | IntelliJ HTTP Client (`src/test/http/*.http`) |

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
NAVER_CLIENT_ID=네이버 개발자센터에서 발급받은 Client ID
NAVER_CLIENT_SECRET=네이버 개발자센터에서 발급받은 Client Secret
```

네이버 로그인은 [네이버 개발자센터](https://developers.naver.com)에 애플리케이션을 등록해야 합니다. 사용 API는 "네이버 로그인", 제공 정보는 "별명"을 선택하고 Callback URL은 `http://localhost:5173/oauth/naver/callback`으로 등록합니다. 다른 주소를 쓰려면 `NAVER_REDIRECT_URI` 환경 변수로 바꿀 수 있습니다.

### 실행
```bash
docker compose up --build
```

서버가 실행되면 `http://localhost:8080/swagger-ui.html`에서 API 문서를 확인할 수 있습니다. 화면은 [booklog-web](https://github.com/lasldl/booklog-web) 저장소에서 실행합니다.

### 테스트
```bash
./gradlew test
```

통합 테스트는 Testcontainers로 MySQL 컨테이너를 자동으로 띄우므로 Docker가 실행 중이어야 합니다. 외부 API 키는 테스트용 값이 들어가 있어 따로 설정하지 않아도 됩니다.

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
- [x] 프론트엔드 (React, [booklog-web](https://github.com/lasldl/booklog-web))
- [x] 모임 탈퇴·추방·모집 재개·해산
- [x] 모임 게시판 (글·댓글·공지 고정, 말머리, 미리보기)
- [x] 내 기록·서재·내 모임 목록 페이징
- [x] 확장 기능: 네이버 로그인, 리뷰 좋아요, 월별 독서 통계
- [ ] Flyway 도입 (`ddl-auto` 대신 마이그레이션으로 테이블 관리)
- [ ] Oracle Cloud(OCI) 배포 및 자동 배포(CD)
- [ ] 모임 해산 시 게시판 삭제를 이벤트로 분리 (group ↔ board 패키지 순환 참조 제거)
- [ ] 더 보기 목록을 offset 방식에서 커서 방식으로 바꾸기 (항목이 추가·삭제될 때 건너뛰거나 중복되는 문제)