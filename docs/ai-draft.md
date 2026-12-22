# 사진으로 AI 게시글 초안 만들기

백엔드의 Git 제외 파일 `.env`에 `GMS_API_KEY`를 설정한 후 `docker compose up -d --build api`를 실행한다. 기본 모델은 `gpt-4o-mini`이며 사용 가능한 이미지 입력 모델을 `GMS_MODEL`로 지정할 수 있다. Docker 밖에서 서버를 직접 실행하는 경우 `ATELIER_AI_GMS_KEY`와 `ATELIER_AI_GMS_MODEL`을 사용한다. 키는 프론트 환경 변수에 넣지 않는다.

세 가지 작성 화면에서 사진을 선택하고 AI 초안 버튼을 누르면 브라우저가 사진 한 장을 축소해 서버로 보낸다. 서버는 로그인 여부를 검증한 뒤 GMS OpenAI 호환 Chat Completions API로 사진을 전달한다. 제목과 본문을 미리 보고 적용할 수 있으며, 작성 화면에서 수정하거나 그대로 게시할 수 있다. 선택한 사진과 생성 초안은 이 API에서 DB에 저장하지 않는다.

`POST /posts/ai-draft`는 multipart의 `image`(JPEG, 최대 3MB)와 `kind`(community, sale, auction)를 받는다. 미설정이면 503, 호출 한도에 닿으면 429, 외부 응답 실패 시 502를 반환한다. 서버 1대당 동시 요청은 3개이며, 같은 회원은 20초에 한 번 요청할 수 있다. 설정이 없어도 일반 작성·저장은 계속 가능하다.
