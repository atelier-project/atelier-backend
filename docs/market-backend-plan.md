# Atelier 판매·경매 백엔드 설계안

## 1. 기존 프로젝트 분석

백엔드 ssafy의 기준 커밋은 229a9c1이다. 현재 작업 공간에는 catalog-v3/v4와 거래 목록 조회 코드가 별도로 남아 있다. Java 25, Spring Boot 4, MyBatis XML 및 SQL Mapper, MySQL 8.4, Docker Compose를 사용한다. 로그인 세션을 SessionPrincipalFilter에서 Principal로 전달하고 RequestMember에서 활성 회원을 확인한다. API 예외는 기존 ApiException과 GlobalExceptionHandler의 응답 형식을 따른다. 테스트는 기존 JUnit·Spring HTTP 테스트와 같은 구조로 추가한다. 시간은 기존 ADR의 Asia/Seoul 기준과 오프셋 없는 응답 계약을 유지한다.

## 2. 구현 상태와 명세 확인이 필요한 항목

- 작업 공간의 GET /market/listings는 market_listing과 general_post를 연결한 데모 조회다. 잠금, 예약, 입찰 원장, 주문, 결제 및 종료 작업은 없다.
- 프론트 등록, 구매 요청, 입찰, 즉시 구매는 브라우저 상태에 저장한다. UI는 배송·직거래 정보, 임의의 종료 시각, 선택적 즉시 구매가를 받으며 최소 입찰액을 현재가 + 1,000원으로 계산한다.
- 기존 설계에서 general_post는 커뮤니티 전용이며 거래 게시물과 구분한다. 데모 조인을 유지한 채 실거래 엔티티로 승격하면 충돌한다. 거래 원본을 별도 테이블로 만들고 현재 데모를 새 모델로 이관하는 방안을 권장한다. 목록 응답은 호환용으로 유지한다.
- 현 화면의 즉시 구매는 곧바로 거래 종료 처리한다. 요구사항에서는 결제 예약과 결제 확인이 필요하다. 화면에 결제 대기 상태를 추가한다.
- 1,000원 고정 증분 대신 등록 시 설정 가능한 증분을 두고 기존 UI 기본값을 1,000원으로 유지한다. 첫 입찰은 시작가 이상을 권장한다. 입찰 허용 구간은 서버 기준 시작 이상·종료 미만이다.
- 권장 정책은 입찰이 생기면 즉시 구매를 닫고, 낙찰자가 미결제하면 차순위에 자동 양도 없이 유찰과 구분된 DEFAULTED로 끝내는 것이다. 결제 수단은 첫 구현에서 개발 환경 전용 모의 PG를 사용한다. 실제 PG와 결제 기한, 직거래의 결제 처리 여부는 확정이 필요하다.

## 3. 기능 범위

| 우선순위 | 판매 | 경매 | 공통 |
|---|---|---|---|
| P0 | 등록·조회·수정·취소, 예약, 만료 복구, 완료, 본인 구매 차단 | 등록·조회·수정·취소, 입찰 검증과 이력, 즉시 구매 예약, 자동 마감, 유찰·낙찰, 결제 주문과 미결제 | 정수 원화, 멱등 키, 결제 금액 검증, 모의 승인·실패·환불·상태 대사, 권한과 동시성 검증 |
| P1 | 주문 상세·내역, 실제 PG 샌드박스 연동, 운영용 대사와 환불 | 자동 연장, 최고가·낙찰 알림, SSE | Outbox, 부하 측정과 대시보드 |
| P2 | 배송 상태 추적 | 시청자 수, 자동 입찰, 보증금 | Redis 기반 이벤트 배포 등 운영 확장 |

실제 PG로 출시할 때는 검증된 웹훅, 환불과 대사가 출시 조건이다.

## 4. 예외와 경쟁 조건

예약 경쟁은 작품당 예약 성공 1건으로 제한한다. 입찰 동액 경쟁은 먼저 커밋한 유효 입찰만 받아들인다. 다른 금액은 잠금 획득 후 당시 최고가를 기준으로 다시 검증한다. 마감과 입찰은 같은 경매 행 잠금을 사용하며 잠금 획득 후 서버 시각을 검사한다. 낙찰 작업을 재실행해도 경매별 낙찰 주문 키가 중복 생성을 막는다. 소유자 작업은 예약·입찰·마감 상태에 따라 409를 반환하고, 비소유자의 수정은 403으로 처리한다.

## 5. 동시성 기술 선정

| 기술 | 판단 |
|---|---|
| MySQL 비관적 잠금 | PK로 한 행을 SELECT FOR UPDATE하여 입찰·마감과 결제 반영을 직렬화한다. 여러 서버에서 공통 적용된다. 인기 경매는 대기 시간이 늘 수 있어 트랜잭션을 짧게 유지한다. |
| 조건부 UPDATE | AVAILABLE 상태에서 RESERVED 전이를 한 쿼리로 수행하고 영향받은 행 수를 확인한다. 상태 전이가 단순한 예약·만료에 적합하다. |
| DB 유일 제약 | 멱등 요청, PG 주문·승인·이벤트 식별자, 낙찰 주문의 중복을 차단한다. 행 잠금 및 상태 검증과 함께 사용한다. |
| 낙관적 잠금 | MyBatis에서 version 조건으로 가능하다. 경합이 적은 수정에 유용하다. 동일 경매에 집중되는 입찰은 충돌과 재시도 증가가 예상돼 첫 구현에서는 비교 대상으로 둔다. |
| Redis 분산 락 | 별도 서비스와 임대 만료, 재획득, 장애 처리가 필요하다. DB 트랜잭션 정합성은 여전히 필요하므로 우선 도입하지 않는다. |
| 격리 수준 | 현재 InnoDB 설정을 확인한 뒤 기존 격리 수준을 유지한다. 일반 조회 스냅샷으로 쓰기 결정을 하지 않고, PK 잠금 조회와 상태 조건으로 보호한다. |

잠금을 여러 행에 잡는 순서는 거래 → 주문 → 결제로 고정한다. DB가 교착으로 롤백한 경우에만 새 트랜잭션에서 같은 멱등 키로 제한 재시도한다. 상태 충돌은 재시도하지 않으며, 잠금 시간 초과나 결과 불명은 조회·대사 경로로 보낸다.

## 6. 도메인과 ERD 제안

```mermaid
erDiagram
    member ||--o{ trade_listing : sells
    trade_listing ||--o{ listing_photo : contains
    trade_listing ||--o| auction : configures
    auction ||--o{ bid : receives
    member ||--o{ bid : places
    trade_listing ||--o{ trade_order : reserves
    member ||--o{ trade_order : buys
    trade_order ||--o{ payment_attempt : pays
    payment_attempt ||--o{ payment_event : receives
```

trade_listing은 소유자, 제목·설명, 배송 조건, 금액, 예약 상태 및 만료 시각을 보관한다. auction은 시작가·증분·종료일·최고 입찰 ID를 갖고, bid는 수정 없이 쌓는다. trade_order는 유형과 결제 금액을 스냅샷으로 기록한다. 반복 예약을 허용하되 작품 행에는 활성 주문을 하나만 연결한다. 낙찰 주문에는 경매별 유일 키를 둔다. 별도 request_idempotency에 회원·행위·키의 유일 제약과 요청 본문 지문·결과 식별자를 둔다. 주문과 결제는 이력 보존을 위해 거래글의 삭제 연쇄에 포함하지 않는다. 거래용 사진 연결은 별도 모델을 사용하며 기존 커뮤니티 첨부 계약은 유지한다.

## 7. API 설계

| API | 계약 |
|---|---|
| GET /market/listings, GET /market/listings/{id} | 목록 호환 유지. 상세에 상태, 현재가, 시작가, 최소 입찰액, 종료 시각, 서버 시각과 허용 행동 반환 |
| POST /market/listings, PATCH /market/listings/{id} | 소유권·사진·가격·시간 검증. 경매 시작과 종료 조건을 서버에서 검증 |
| POST /market/listings/{id}/cancel | 판매자만 요청. 예약 중이거나 경매 진행 정책상 취소 불가면 409 |
| POST /market/listings/{id}/orders | 일반 구매 또는 즉시 구매 예약. 금액은 서버에서 읽고 Idempotency-Key 적용 |
| POST /market/auctions/{id}/bids | 원하는 금액만 입력. Idempotency-Key 적용. 응답에 입찰 ID와 갱신된 가격·종료 시각 반환 |
| GET /market/auctions/{id}/bids | 커서 기반 이력. 공개 응답에는 익명화된 표시 정보 사용 |
| GET /market/orders/{id}, GET /market/orders/me | 주문 당사자만 조회 |
| POST /market/orders/{id}/payments | 결제 시도 생성, 서버 주문 금액 검증, 멱등 키 적용 |
| POST /market/payments/webhooks/{provider} | PG 검증 및 이벤트 유일 키 적용. 금액이나 주문 식별자가 다르면 주문을 확정하지 않음 |
| POST /market/orders/{id}/refunds | 정책에 따른 권한과 결제 상태 검증. 중복 환불 방지 |

같은 키와 동일한 입력은 이전 성공 결과를 반환한다. 같은 키와 다른 입력은 409다. 오류는 기존 에러 응답 형식을 따른다. 결제·웹훅 API와 취소 정책은 실제 PG 계약 확정 시 세분화한다.

## 8. 상태 전이

```text
판매  AVAILABLE → RESERVED → SOLD
                  RESERVED → AVAILABLE (실패·만료·결제 확인 후 해제)
      AVAILABLE → CANCELLED

경매  SCHEDULED → ACTIVE → AWARDED → COMPLETED
                          → UNSOLD      AWARDED → DEFAULTED
      SCHEDULED → CANCELLED
      ACTIVE → 즉시 구매 예약 → COMPLETED 또는 ACTIVE/UNSOLD (종료 시각과 결제 결과에 따라)

주문  PENDING → PAID → REFUND_PENDING → REFUNDED
      PENDING → EXPIRED / CANCELLED

결제  REQUESTED → UNKNOWN / APPROVED / FAILED
      UNKNOWN → APPROVED / FAILED (대사)
      APPROVED → REFUND_PENDING → REFUNDED
```

진행 전 경매만 가격·시간 수정이 가능하다. 예약 중인 판매는 구매자만 결제를 진행할 수 있다. 결제가 이미 진행 중이고 외부 결과를 모르면 예약 만료만으로 재판매하지 않는다. PG 대사 결과로 예약을 해제하거나 승인·환불 처리한다. 환불 완료 시 기존 거래 이력을 유지한다.

## 9. 핵심 시퀀스

```mermaid
sequenceDiagram
    participant U as 구매자
    participant A as 거래 API
    participant D as MySQL
    participant P as 결제 제공자
    U->>A: 구매 요청과 멱등 키
    A->>D: 조건부 예약 + 주문 생성 + 멱등 결과 커밋
    A-->>U: 결제 대기 주문
    U->>A: 결제 시도
    A->>D: 결제 시도 저장 및 커밋
    A->>P: 거래 잠금 없이 결제 호출
    P-->>A: 응답 또는 이벤트
    A->>D: 잠금 후 금액·기한 재검증, 상태와 이벤트 기록
```

```text
입찰 → 경매 PK 잠금 → 현재 시각·최고가 재검증 → 입찰 INSERT + 최고 입찰 ID UPDATE → 커밋
마감 → 같은 경매 PK 잠금 → 상태·종료 시각 재검증 → 낙찰 주문 한 건 또는 유찰 → 커밋
```

## 10. 트랜잭션과 장애 대응

입찰 원장과 최고가 갱신은 한 트랜잭션으로 함께 롤백한다. 마감 스케줄러는 상태·시각 인덱스로 후보를 제한하고 항목별 트랜잭션에서 재검증한다. 여러 인스턴스가 같은 후보를 읽어도 결과는 한 건이다. 스케줄러 실행이 끊겨도 다음 실행에서 만료 후보를 다시 읽는다.

외부 API 호출은 DB 트랜잭션 밖에서 한다. 승인 응답이 유실되거나 승인 직후 DB 저장이 실패하면 결제 시도 식별자로 재조회하거나 검증된 중복 웹훅을 통해 반영한다. 주문이 이미 취소·만료됐는데 늦게 승인되면 사용자에게 두 주문을 확정하지 않고 환불 대기와 대사 이력을 남긴다. PG 타임아웃은 UNKNOWN으로 기록하고 백오프로 확인한다. PG 승인 요청 재시도는 동일 PG 멱등 키로만 처리한다.

초기 REST는 데이터를 다시 조회한다. 실시간으로 확장할 때는 조회 갱신이 가능한 알림부터 커밋 후 Spring 이벤트와 SSE를 사용한다. 단방향 시세·입찰·종료 알림에는 SSE가 적합하며 입찰 자체는 REST를 유지한다. 시청자 수 등 양방향 요구가 생길 때 WebSocket을 검토한다. 커밋 직후 프로세스가 종료되어도 전달해야 하는 이벤트는 Outbox에 함께 기록하고 재시도한다. 다중 서버에서는 DB Outbox 기반 공유를 먼저 검토한다. Redis Pub/Sub만으로 전달 보장을 구현하지 않는다.

## 11. 검증 계획

- 단위 테스트로 초깃값, 동일 금액, 경계 시각, 소유권, 예약 만료, 본인 거래, 유찰, 미결제, 환불 규칙을 확인한다. 자동 연장이 추가되면 연장 한도와 마감 경쟁을 포함한다.
- 통합 테스트에서 같은 키의 재전송, 다른 입력의 동일 키, 외부 타임아웃, 승인 후 DB 저장 실패, 중복 이벤트, 늦은 승인 환불, 중복 마감을 검증한다.
- 실제 MySQL에서 JUnit과 ExecutorService, CountDownLatch를 사용해 100개 동시 예약·동액 및 이종 금액 입찰·입찰과 마감·복수 마감·중복 결제 승인을 검증한다. 성공 건수, 원장과 최고 입찰 값, 유일 주문과 환불 건수까지 읽어 확인한다. 현재 Compose MySQL을 활용하고 CI 격리가 필요할 때 Testcontainers를 검토한다.
- k6 또는 JMeter에서 경매 하나 집중과 여러 경매 분산을 따로 실행한다. TPS, 평균·P95·P99, 성공·충돌·실패율, 락 대기·데드락·정합성 위반을 기록한다. 성능 비교는 동일 DB 설정과 시드로 측정한 뒤 보고한다.

## 12. 권장 구현 순서

1. 거래 사진 모델·등록·조회·수정·취소와 데모 데이터 이관. 기존 API 응답과 이미지 계약 회귀 테스트.
2. 판매 예약·만료·멱등 주문, MySQL 100명 경쟁 검증.
3. 경매 입찰 원장·최고가·즉시 구매·동시 종료 및 낙찰 주문.
4. 모의 PG 승인·실패·중복·환불·대사와 화면 등록 및 동작 API 연동.
5. 측정 결과를 바탕으로 SSE, Outbox, 실제 PG 샌드박스, 자동 연장 확장.

## 13. 포트폴리오

같은 작품에 동시 예약 100건을 보내 한 건만 예약되는 장면과, 입찰·마감·결제 웹훅을 중복 실행해도 주문 및 원장이 일치하는 테스트를 시연한다. 상태 전이, 잠금 SQL, 장애 시 대사 흐름과 측정 결과를 함께 제시하면 정합성 보장 근거를 설명할 수 있다.

## 근거 문서

- [MySQL 잠금 조회](https://dev.mysql.com/doc/refman/8.4/en/innodb-locking-reads.html)
- [MySQL 데드락 대응](https://dev.mysql.com/doc/refman/8.4/en/innodb-deadlocks-handling.html)
- [Spring 트랜잭션 이벤트](https://docs.spring.io/spring-framework/reference/data-access/transaction/event.html)
