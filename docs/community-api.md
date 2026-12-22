# 커뮤니티와 고객지원 API

기본 주소는 로컬에서 `http://localhost:8080`이다. 별도 `/api` 접두사는 없다.
로컬 프로필은 localhost의 5173, 5174 포트를 허용한다. 다른 주소는
`ATELIER_FRONTEND_ORIGINS`에 쉼표로 구분해 지정한다.

## 인증과 요청

- 조회는 공개한다. 쓰기는 서버가 인증한 `Principal.getName()`을 숫자 회원 ID로 읽는다. 인증 모듈이 이 값을 설정해야 한다. 로그인 기능은 회원 도메인에서 제공한다.
- 서버는 DB에서 탈퇴 여부와 ADMIN 역할을 확인한다. 작성자만 글과 댓글을 수정하고 작성자 또는 관리자가 삭제한다. 공지와 FAQ 관리는 관리자만 가능하다.
- 브라우저에서 세션을 유지하려면 fetch 옵션에 `credentials: 'include'`를 넣는다. 회원은 ID, 비회원은 세션별로 한국 날짜 하루 한 번 상세 조회수를 올린다. 중복 기록은 앱 메모리에 있어 재시작 때 초기화되며 여러 인스턴스 간 공유되지 않는다.
- 파일 요청 외에는 JSON을 사용한다. 생성은 201, 수정은 200이고 응답은 `{"id":1}` 형태다. 좋아요 변경, 고정 순서 변경, 삭제는 204다. 잘못된 입력은 400, 인증 실패는 401, 권한 부족은 403, 숨김 또는 없는 대상은 404다.

## 회원과 로그인

세션 쿠키로 로그인 상태를 유지한다. 로그인·복구·내 정보 응답은 `{"member":{"id":"1","name":"닉네임","bio":""}}` 형태다.

| 메서드 | 경로 | 요청 |
|---|---|---|
| POST | /verifications/{phone\|email} | value |
| POST | /verifications/{phone\|email}/verify | value, code |
| GET | /nicknames/{nickname}/availability | |
| POST | /register | phone, email, password, nickname, name, birthDate, agreedToTerms. 인증을 먼저 완료해야 한다 |
| POST | /login, /restore | identifier(휴대폰·이메일·닉네임), password |
| POST, GET | /logout, /me | |
| POST | /password-resets | email |
| POST | /password-resets/confirm | token, password |
| GET, PATCH, DELETE | /members/me | 내 정보 조회·변경·탈퇴 |
| PUT | /members/me/profile | multipart: nickname, image, deleteImage |
| GET | /members/{nickname} | 공개 프로필 |
| GET | /members/{nickname}/posts | 그 회원의 작품. page, size |
| GET | /members/me/liked-posts | 좋아요한 작품. page, size |
| GET | /members/me/comments | 내 댓글. page, size(기본 20) |

문자·메일은 실제로 보내지 않고 인증번호와 재설정 링크를 서버 로그에 남긴다.
5회 연속 비밀번호가 틀리면 10분 동안 423을 반환한다.

## 게시글과 댓글

| 메서드 | 경로 | 요청 |
|---|---|---|
| GET | /posts | keyword, page, sort. 24개씩 배열 반환 |
| GET | /posts/{id} | 이미지, 작성자, 좋아요 상태, 댓글 수 포함 |
| POST | /posts | 게시글 본문 |
| PUT, DELETE | /posts/{id} | 수정 시 게시글 본문 전체 |
| GET | /posts/{id}/comments | page, sort. 20개씩 배열 반환 |
| POST | /posts/{id}/comments | `{"content":"멋진 그림이에요"}` |
| PUT, DELETE | /posts/{id}/comments/{commentId} | 수정 시 content 필수, 최대 1,000자 |
| PUT, DELETE | /posts/{id}/like | 좋아요 추가, 취소 |
| PUT, DELETE | /posts/{id}/comments/{commentId}/like | 좋아요 추가, 취소 |

page는 0부터 시작하고 게시글 sort는 latest, likes(기존 popular도 허용), views다. 댓글은 latest, likes, popular를 지원한다. 제목은 1~100자, description은 최대 2,000자다.
ssafy 작성 화면에 맞춰 본문과 사진 중 하나 이상을 받는다. 첫 사진이 대표 사진이다.

```json
{"title":"겨울 정원","description":"첫눈이 온 날","imageIds":[12,13]}
```

## 공지와 FAQ

| 메서드 | 경로 | 요청 |
|---|---|---|
| GET | /notices | page, size(10·20·50), keyword, startDate, endDate. 날짜는 YYYY-MM-DD, 양 끝 포함 |
| GET | /notices/{id} | 본문, 이미지, 첨부파일, 이전 글과 다음 글 |
| POST | /notices | title, content, imageIds, fileIds |
| PUT, DELETE | /notices/{id} | 수정 시 공지 본문 전체 |
| PUT | /notices/pins | 순서대로 ID 배열 최대 3개. 빈 배열은 전체 해제 |
| GET | /faqs | 작성 순서대로 전체 배열 |
| POST | /faqs | title, content |
| PUT, DELETE | /faqs/{id} | 수정 시 title, content 필수 |

공지와 FAQ의 제목은 최대 100자다. 공지 본문은 MySQL TEXT 크기까지, FAQ 답변은 1,000자까지 받는다.
공지 본문은 입력 문자열 그대로 반환하므로 HTML로 렌더링할 경우 반드시 안전하게 정제한다.

## 파일

multipart/form-data의 file 필드로 한 번에 한 파일씩 전송한다. 응답의 id를 작성·수정 요청에 넣는다.
수정 시 유지할 기존 파일도 ID 배열에 넣어야 한다. 생략한 배열은 빈 배열로 처리하고 빠진 파일을 삭제한다.

| 메서드 | 경로 | 용도 |
|---|---|---|
| POST | /posts/images | 작품 사진. 글당 최대 10장 |
| GET | /posts/{id}/images/{fileId} | 작품 사진. 응답의 상대 경로 앞에 API 기본 주소를 붙인다 |
| POST | /notices/files?image=true | 공지 사진 |
| POST | /notices/files | 공지 첨부파일. 공지당 최대 5개 |
| GET | /notices/{id}/files/{fileId} | 공지 사진 또는 원본 이름으로 첨부 다운로드 |

파일당 최대 10MB다. 사진은 JPG·PNG·GIF·WebP, 첨부는 PDF·JPG·PNG·DOCX·XLSX·PPTX·HWP를 받는다.
기본 저장 위치는 `~/.atelier/uploads`이며 `ATELIER_UPLOAD_DIR`로 변경할 수 있다.
매일 한국 시간 03시 15분에 24시간 넘게 연결되지 않은 업로드를 정리한다.

## 보관 및 삭제

직접 삭제한 게시글·댓글·공지·FAQ는 즉시 조회에서 제외한다. 매일 한국 시간 03시 30분에
deleted_at 기준 30일 이상 경과한 행을 한 번에 최대 100건씩 처리한다.
게시글을 영구 삭제하면 자식 댓글과 좋아요, 대회·작업실·전시 연결도 외래 키로 삭제된다.
게시글 사진과 공지 사진·첨부는 대상 종류와 ID를 함께 검사한다. 파일 본체는 DB 커밋 후에만 제거한다.
파일 시스템 오류는 서버 로그에 남는다. 회원 탈퇴 및 익명화는 이 작업에서 처리하지 않는다.
ATELIER_RETENTION_CRON 환경변수에 "-"를 지정하면 30일 정리 일정만 중지된다.

## 홈과 댓글의 추가 조회

- 홈은 GET /home/feed?size=4&page=0으로 시작한다. hasNext가 true이면 다음 page를 요청한다.
- 댓글은 GET /posts/{id}/comments?format=screen&sort=latest&page=0으로 시작한다.
  추천순은 sort=likes이며 정렬 변경 시 page=0부터 다시 조회한다. 응답은 20개 단위 배열이다.
  게시글 상세의 comments가 전체 개수이고, 현재 표시 개수와 비교해 더 보기 버튼을 표시한다.
- [테이블 관계와 삭제 범위](community-schema.md)


## 기존 MySQL 볼륨 업데이트

새 Docker 볼륨은 초기화 시 01-schema.sql과 02-community.sql을 순서대로 실행한다.
기존 볼륨은 Compose의 prepare가 02-community.sql을 자동 적용한다. 단독 MySQL 컨테이너에서 수동 적용할 때만 아래 명령을 사용한다.
이 스크립트는 기존 테이블과 데이터를 유지한다.

```powershell
docker compose up -d --wait mysql
docker compose exec mysql sh -c 'mysql -uroot -p "$MYSQL_DATABASE" < /docker-entrypoint-initdb.d/02-community.sql'
```

비밀번호 요청 시 로컬 MySQL root 암호를 입력한다. 다른 MySQL 환경은 관리 도구에서
`docker/mysql/init/02-community.sql`을 실행한다. 대상 DB는 atelier다.

Compose의 체험 모드는 예제 데이터를 자동 적용한다. 수동 설치 시 atelier를 선택한 뒤 `docker/mysql/examples/community.sql`을 실행하면 현재 주·월의
대회 및 주제 3개, 작업실 2개, 전시 1개가 생긴다. 표지 경로는 프론트 public/mock 기준이다.
기존 ID는 덮어쓰지 않는다. 작품과 회원 데이터는 생성하지 않는다. 운영자가 studio_work와
exhibition_work에 공개 게시글 ID와 순서를 등록하면 갤러리에 표시된다.

## 커뮤니티 검색과 화면 응답

```http
GET /posts?keyword=blue%20winter&sort=views&multiplePhotos=true&popularOnly=false&page=0&size=24&format=screen
```

- 제목·본문·닉네임에서 공백으로 나눈 모든 검색어를 찾는다. multiplePhotos는 사진 2장 이상, popularOnly는 활성 회원의 좋아요 1개 이상이다.
- size(1~100), paged=true 또는 format=screen을 지정하면 content, totalElements, totalPages, hasNext, page, size를 반환한다. 모두 생략하면 기존 배열 응답을 유지한다.
- 게시글 목록·상세와 댓글 목록에서 format=screen을 쓰면 ID가 문자열이고 author에 작성자 정보를 담는다. 사진은 절대 주소 배열 images와 수정용 imageIds로 구분한다. 댓글 본문은 text로 반환한다. 최초 작성 시각과 수정 시각이 같으면 updatedAt은 null이다. likes는 서버 집계값이고 liked는 현재 회원의 상태다.

## 홈·대회·작업실·전시

| 메서드 | 경로 | 동작 |
|---|---|---|
| GET | /home/feed | 커뮤니티 최신순, 기본 4개, page와 size 지원 |
| GET | /home/artists | 사진 게시글을 최근에 올린 작가 5명과 각 3개 미리보기 |
| GET | /home/highlights | 화면과 동일하게 전체 기간 사진 게시글 중 좋아요 상위 10개 |
| GET | /contests | 한국 시간 기준 시작 시각 이상, 종료 시각 미만인 대회와 주제 |
| GET | /contests/{id} | 대회 안내 및 기간 |
| GET | /contests/{id}/candidates | 로그인한 회원의 사진이 있는 작품 |
| GET | /contests/{id}/entries | 참가 작품, 홈에서는 size=4 |
| POST | /contests/{id}/entries | 본인 작품 제출. 본문은 {"postId":123}. 중복 또는 기간 외 요청은 409 |
| GET | /studios | keyword, region, joinedOnly로 검색. joinedOnly=true는 로그인 필요 |
| GET | /studios/regions | 지역 필터 목록 |
| GET | /studios/{id} | 소개, meeting 모임 안내, 회원 수, 가입 여부 |
| PUT, DELETE | /studios/{id}/membership | 가입 또는 탈퇴. 성공 시 204 |
| GET | /studios/{id}/works | 공동 갤러리 |
| GET | /studios/{id}/messages | 가입자만 최근 50건을 시간순 조회. after 또는 before에 메시지 ID 하나를 지정해 추가 조회 |
| POST | /studios/{id}/messages | 가입자만 전송. 본문은 {"text":"안녕하세요"}. 최대 1,000자 |
| GET | /exhibitions | 전체 전시. activeOnly=true는 한국 날짜 기준 진행 중인 전시 |
| GET | /exhibitions/{id} | 제목, 설명, 종류, 표지, 기간 |
| GET | /exhibitions/{id}/works | 전시 작품 |

참가 후보·참가작·공동 갤러리·전시 작품은 page=0, size=24가 기본이며 최대 100개까지 조회한다.
홈과 갤러리는 커뮤니티 게시글만 대상으로 한다. 채팅은 HTTP 추가 조회 방식이다.
