# Changelog

## [Unreleased]

### Added

- 게시글 댓글 좋아요 API와 일별 조회수 구현

- 공지와 FAQ 조회 API 통합

- 게시글과 댓글 좋아요 추가 및 취소 구현

- 댓글 작성과 수정 및 정렬 조회 구현

- 게시글 저장과 검색 및 작성자 권한 검증 구현

- Docker Compose로 MySQL 8.4.13을 실행하고 볼륨에 데이터를 보관하는 로컬 개발 환경 구성
- 최초 실행 시 Atelier v1.0 테이블 8개를 생성하는 초기화 스크립트 추가
- 로컬 DB 계정 설정을 위한 환경변수 예시 파일(`.env.example`) 추가

### Changed

- 로컬 환경변수 파일(`.env`, `.env.*`)을 Git 추적 대상에서 제외하고 `.env.example`은 공유 대상에 유지
