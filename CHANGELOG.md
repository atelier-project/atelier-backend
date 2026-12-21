# Changelog

## [Unreleased]

### Added

- Docker Compose로 MySQL 8.4.13을 실행하고 볼륨에 데이터를 보관하는 로컬 개발 환경 구성
- 최초 실행 시 Atelier v1.0 테이블 8개를 생성하는 초기화 스크립트 추가
- 로컬 DB 계정 설정을 위한 환경변수 예시 파일(`.env.example`) 추가
- Spring Boot Docker Compose 지원 추가(앱 실행 시 MySQL 컨테이너 자동 실행, 접속 정보 자동 연결)

### Changed

- 로컬 환경변수 파일(`.env`, `.env.*`)을 Git 추적 대상에서 제외하고 `.env.example`은 공유 대상에 유지
- 로컬 MySQL 호스트 포트 3306 → 3307 변경(PC에 설치된 MySQL과 충돌 방지)
- application-local.yaml의 datasource 설정 제거(DB 접속 정보는 .env에서만 관리)
