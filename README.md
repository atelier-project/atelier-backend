# atelier-backend

## 로컬 실행

처음 내려받았다면 .env.example을 .env로 복사한 뒤 로컬 DB 사용자와 비밀번호를 설정한다.
기존 MySQL 볼륨을 사용할 때는 처음 만든 계정 설정을 유지한다.

```sh
docker compose up -d --build
docker compose ps -a
```

MySQL이 준비되면 prepare가 추가 테이블을 생성하고 로컬 샘플을 넣는다.
prepare가 Exited (0)이면 성공이다. 이후 Spring Boot가 http://localhost:8080 에서 실행된다.
프론트 저장소에서 npm run dev로 화면을 열고 로그인 화면의 ‘체험 계정으로 시작하기’를 선택한다.
별도로 Spring Boot를 실행할 필요가 없다.

- mysql_data와 uploads 볼륨에 DB와 사진을 보관한다. docker compose down은 두 볼륨을 유지한다.
  볼륨 삭제 옵션을 사용하면 작성한 데이터도 사라진다.
- docker/demo/catalog.sql은 atelier_demo_version에 catalog-v1이 없을 때 한 번 실행한다.
  docker/demo/images.txt에 따라 없는 예제 파일만 복사한다. 기존 업로드와 수정한 글은 덮어쓰지 않는다.
- 커뮤니티 작품 23개와 사진 51건을 포함한다. 원본의 좋아요와 작업실 인원수를 재현하려고
  예제 회원 5명, 일반 권한 체험 계정 1명, 로그인 불가 독자 128명을 사용한다.
  예제 회원과 작품은 음수 ID를 사용한다. 필수 데이터에 충돌이 있으면 prepare 로그를 확인한다.
- 대회 일정은 최초 설치 시점의 주·월을 기준으로 생성한다. 기간이 지난 대회는 자동 연장하지 않는다.
- 체험 계정은 로컬 개발용 공유 계정이다. 기존 계정 로그인과 별개로 서버 세션을 사용한다.
  .env에 ATELIER_DEMO_ENABLED=false를 설정하고 Compose를 다시 실행하면
  체험 세션 API와 예제 초기화를 끈다. 이미 저장된 행은 유지된다.
- 개발 환경 전용 구성이다. API와 MySQL 포트는 호스트 루프백에만 연결한다.
  실제 회원 인증 서버를 연결할 때는 체험 모드를 끈다.


[커뮤니티 API 및 기존 MySQL 볼륨 업데이트 방법](docs/community-api.md)
Atelier - 예술 작품 커뮤니티·매매 서비스 백엔드
