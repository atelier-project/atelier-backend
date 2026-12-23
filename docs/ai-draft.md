# 사진으로 AI 게시글 초안 만들기

백엔드의 Git 제외 파일 `.env`에 `GMS_API_KEY`를 설정한 후 `docker compose up -d --build api`를 실행한다. 기본 모델은 `gpt-4o-mini`이며 사용 가능한 이미지 입력 모델을 `GMS_MODEL`로 지정할 수 있다. Docker 밖에서 서버를 직접 실행하는 경우 `ATELIER_AI_GMS_KEY`와 `ATELIER_AI_GMS_MODEL`을 사용한다. 키는 프론트 환경 변수에 넣지 않는다.

세 가지 작성 화면에서 사진을 선택하고 AI 초안 버튼을 누르면 브라우저가 사진 한 장을 축소해 서버로 보낸다. 서버는 로그인 여부를 검증한 뒤 Spring AI `ChatClient`로 GMS에 사진을 전달한다. 모델은 `getArtworkDetails` 도구를 호출해 작성 기준과 요청에 포함된 작품 정보를 조회하고, 그 결과를 사용해 초안을 작성한다. 도구는 조회만 수행하며 호출 여부는 서버 로그에서 확인할 수 있다. 제목과 본문을 미리 보고 적용한 뒤 수정하거나 게시할 수 있다. 사진과 초안은 이 API에서 DB에 저장하지 않는다.

`POST /posts/ai-draft`는 multipart의 `image`(JPEG, 최대 3MB)와 `kind`(community, sale, auction)를 받는다. 판매와 경매에서는 작품 크기(`dimensions`), 상태(`condition`), 거래 방식(`delivery`)을 선택적으로 전달한다. 도구는 입력된 값만 반환하고 직거래 장소는 보내지 않는다. 초안 본문에 빠진 입력값은 서버가 원문 그대로 보충한다. 미설정이면 503, 호출 한도에 닿으면 429, 외부 응답 실패 시 502를 반환한다. 서버 1대당 동시 요청은 3개이며, 같은 회원은 20초에 한 번 요청할 수 있다. 설정이 없어도 일반 작성·저장은 계속 가능하다.
