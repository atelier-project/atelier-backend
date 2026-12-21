# 커뮤니티와 고객지원 API

기본 주소는 로컬에서 `http://localhost:8080`이다. 별도 `/api` 접두사는 없다.
로컬 프로필은 localhost의 5173, 5174 포트를 허용한다. 다른 주소는
`ATELIER_FRONTEND_ORIGINS`에 쉼표로 구분해 지정한다.

## 인증과 요청

- 조회는 공개한다. 쓰기는 서버가 인증한 `Principal.getName()`을 숫자 회원 ID로 읽는다. 인증 모듈이 이 값을 설정해야 한다. 로그인 기능은 회원 도메인에서 제공한다.
- 서버는 DB에서 탈퇴 여부와 ADMIN 역할을 확인한다. 작성자만 글과 댓글을 수정하고 작성자 또는 관리자가 삭제한다. 공지와 FAQ 관리는 관리자만 가능하다.
- 브라우저에서 세션을 유지하려면 fetch 옵션에 `credentials: 'include'`를 넣는다. 회원은 ID, 비회원은 세션별로 한국 날짜 하루 한 번 상세 조회수를 올린다. 중복 기록은 앱 메모리에 있어 재시작 때 초기화되며 여러 인스턴스 간 공유되지 않는다.
- 파일 요청 외에는 JSON을 사용한다. 생성은 201, 수정은 200이고 응답은 `{"id":1}` 형태다. 좋아요 변경, 고정 순서 변경, 삭제는 204다. 잘못된 입력은 400, 인증 실패는 401, 권한 부족은 403, 숨김 또는 없는 대상은 404다.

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

page는 0부터 시작하고 sort는 latest 또는 popular다. 제목은 1~100자, description은 최대 2,000자다.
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
