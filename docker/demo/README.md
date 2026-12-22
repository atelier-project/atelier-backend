# 커뮤니티 데모 데이터 v2

저장소 루트에서 `.env.example`을 참고해 `.env`를 설정한다. 기존 DB가 있으면 동일한 계정 정보를 유지한다.

```sh
docker compose up -d --build
docker compose logs prepare
docker compose ps -a
```

prepare가 종료 코드 0과 `Atelier catalog-v2 ready`를 남기면 API가 시작된다. MySQL은 3308, API는 8080을 사용한다. 프론트에서 `npm run dev`를 실행한 뒤 커뮤니티를 연다. Vite 개발 서버의 localhost 및 127.0.0.1에서 API 기본 포트는 8080이다. 다른 환경에서는 `VITE_API_BASE_URL`을 설정한다.

## 계정

- 작가 70명의 닉네임은 두 번째 명세의 작성자 ID다. 닉네임 또는 `닉네임@demo.invalid`와 공통 개발 비밀번호 `Atelier1234`로 로그인한다. DB에는 계정별 BCrypt 해시를 넣는다.
- 예를 들어 `mom_jihoo7`은 프로필이 있고 `abstract_cho`는 기본 프로필이다. 작가 1~40에게 순서대로 사진을 연결했다. 이름·전화·생년월일은 테스트용 합성 데이터다.
- 별도 체험 계정은 개발 화면에서 `ssafy` / `ssafy`로 접속한다. 관리자 권한을 제공하지 않는다.
- 개발 전용이다. 최초 설치 전에 `ATELIER_DEMO_ENABLED=false`로 지정하면 데모 데이터를 넣지 않는다. 이미 설치된 DB에서 이 옵션만 꺼도 기존 작가 계정과 비밀번호는 그대로 남으므로 외부에 공개하지 않는다.

## 데이터와 재실행

1. MySQL은 새 볼륨에서 init SQL을 실행한다. prepare는 기존 볼륨에도 02-community.sql과 03-genre.sql을 적용해 장르 컬럼을 준비한다.
2. images.txt에 따라 WebP 파일을 uploads 볼륨에 복사한다. DB에는 게시글별 upload_file과 회원별 profile_image_path를 저장한다. 재실행 시 DB에서 연결이 끊긴 이미지는 다시 만들지 않는다.
3. catalog.sql, examples/community.sql, seed/*.sql을 순서대로 한 트랜잭션에서 처리한다. catalog-v2 설치 표시도 함께 커밋한다. ID나 닉네임이 충돌하면 DB 변경을 롤백한다. 로그에서 충돌 원인을 확인한 뒤 다시 실행한다.
4. 기존 v1이 있으면 구버전 예시 작성자와 이미지가 일치하고 수정 이력이나 별도 댓글·좋아요가 없는 샘플 글을 소프트 삭제한다. 30일 뒤 기존 정리 작업의 적용을 받는다. 기존 회원·공지·FAQ와 사용자 글은 유지한다. v1 데이터가 남은 경우 전체 행 수가 신규 설치와 다를 수 있다.

신규 설치 시 게시글 140개, 댓글 623개, 글 좋아요 2,258개, 댓글 좋아요 687개, 작업실 가입 78건, 작업실 작품 40개, 채팅 6개, 대회 참가 27건, 전시 작품 24개, 공지·FAQ 각 10개를 제공한다. 작성 시점과 반응은 설치 시각을 기준으로 계산한다. 조회수는 게시글 컬럼에 저장한다.

## 검증 및 원본 관리

```sh
python docker/demo/verify_seed.py
```

API가 기동된 직후 실행하면 명세와 140개 게시물의 제목·본문·장르, 2차 작성자, 사진 180장의 실제 응답 바이트를 비교한다. 사용자가 작품을 편집하거나 삭제한 뒤에는 초기값 검증이 실패할 수 있다.

팀원은 WebP와 SQL만으로 실행할 수 있다. 원본 PNG는 Git에서 제외하므로 별도로 보관한다. 원본이 있는 개발 PC에서만 다음 명령으로 재생성한다.

```sh
python -m pip install Pillow bcrypt
python docker/demo/encode_images.py
python docker/demo/generate_seed.py
```

- images/art, images/user 하위 PNG를 읽어 images/webp에 저장한다. 작품은 비율을 유지하고 긴 변 1920px 이내, 프로필은 중앙 정사각형 512px이다.
- 마크다운 2개를 이미지 ID로 연결한다. 1차 명세에는 작성자 열이 없어 generate_seed.py의 AUTHORS 배열에 2차 작가 번호를 지정했다. 댓글과 좋아요는 고정 난수로 생성하며 비밀번호 해시는 실행마다 달라진다.
- 설치 후 SQL을 다시 생성해도 이미 적용된 버전은 재실행되지 않는다. 이후 변경은 새 버전에서 차이만 반영한다. 기존 버전 행을 지우거나 실제 볼륨을 초기화하지 않는다.
