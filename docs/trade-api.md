# 거래 API 구현 범위

신규 거래는 trade_listing, trade_bid, trade_order에 저장된다. 이전 데모 목록의 GET /market/listings 계약은 유지한다. 신규 API 경로는 /market/trades다. 판매 및 경매 프론트 화면의 기존 브라우저 데모 동작은 별도 작업에서 연결한다.

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | /market/trades?page=0 | 거래 목록 |
| GET | /market/trades/{id} | 상세·사진 ID·서버 시간·최소 입찰가 |
| POST | /market/trades/images | multipart file 업로드 |
| POST | /market/trades | 거래 등록 |
| PUT | /market/trades/{id} | 판매자 수정 |
| POST | /market/trades/{id}/cancel | 판매자 취소 |
| POST | /market/trades/{id}/orders | 판매 예약 또는 경매 즉시 구매 예약 |
| POST | /market/trades/{id}/bids | JSON amount로 입찰 |
| GET | /market/trades/{id}/bids?before= | 입찰 이력. 공개 사용자 ID는 제외 |
| GET | /market/orders/{id} | 판매자 또는 구매자 주문 조회 |
| GET | /market/orders/me?before= | 내 주문과 판매 주문 목록 |
| POST | /market/orders/{id}/demo-payment | 구매자 모의 결제. approved 입력 |
| POST | /market/orders/{id}/demo-refund | 판매자 모의 전액 환불 |

등록 요청은 kind(SALE 또는 AUCTION), title, description, price, imageIds를 받는다. 경매는 startsAt·endsAt을 받으며 buyNow는 선택이다. minimumStep 생략 시 1000원이다. 시간은 Asia/Seoul 기준 LocalDateTime이다. 예약은 15분, 낙찰 결제는 24시간이 기본이다. 실패한 모의 결제 시 판매 예약은 해제되고 낙찰은 DEFAULTED로 이동한다. 모의 환불은 환불 이력과 주문 상태에 반영하며 기존 작품은 거래 완료 상태에 남는다.

주문·입찰·모의 결제·모의 환불에는 Idempotency-Key 헤더가 필요하다. 영문·숫자와 점, 밑줄, 하이픈 1–93자를 받는다. 모의 결제·환불은 local 프로필과 데모 설정이 활성화된 환경에서만 노출한다. 실제 PG와 외부 이벤트, Outbox, SSE는 아직 연동하지 않았다.

기존 Docker 볼륨에서 `docker compose run --rm prepare` 후 `docker compose up -d --build`로 실행한다. `python docker/demo/verify_trade.py`는 로컬 데모 계정으로 100개 예약 요청과 동액 입찰 요청을 보내고 중복 승인 결과를 검증한다. 스크립트가 테스트용 거래를 생성하므로 데이터가 들어 있어도 되는 개발 DB에서 실행한다.
