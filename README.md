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
프론트 저장소에서 npm run dev로 화면을 열고 아래의 개발 계정으로 로그인한다.
별도로 Spring Boot를 실행할 필요가 없다.

- mysql_data와 uploads 볼륨에 DB와 사진을 보관한다. docker compose down은 두 볼륨을 유지한다.
  볼륨 삭제 옵션을 사용하면 작성한 데이터도 사라진다.
- [데모 설치와 검증](docker/demo/README.md) · 닉네임 `mom_jihoo7`, 비밀번호 `Atelier1234`로 로그인한다.
  초기 데이터에 작가 70명, 작품 140개, 프로필 사진 40장과 댓글·좋아요·대회·작업실·전시를 포함한다.
  공유 체험 계정은 `ssafy` / `ssafy`를 사용한다.
- 기존 DB의 변경 없는 구버전 예시 글은 조건에 따라 소프트 삭제된다. 변경 전 필요한 데이터는 백업한다.
- 대회 일정은 최초 설치 시점의 주·월을 기준으로 생성한다. 기간이 지난 대회는 자동 연장하지 않는다.
- 체험 계정은 로컬 개발용 공유 계정이다. 기존 계정 로그인과 별개로 서버 세션을 사용한다.
  .env에 ATELIER_DEMO_ENABLED=false를 설정하고 Compose를 다시 실행하면
  체험 세션 API와 예제 초기화를 끈다. 이미 저장된 행은 유지된다.
- 개발 환경 전용 구성이다. API와 MySQL 포트는 호스트 루프백에만 연결한다.
  실제 회원 인증 서버를 연결할 때는 체험 모드를 끈다.


[커뮤니티 API 및 기존 MySQL 볼륨 업데이트 방법](docs/community-api.md)
Atelier - 예술 작품 커뮤니티·매매 서비스 백엔드

[사진 기반 AI 초안 설정](docs/ai-draft.md)
