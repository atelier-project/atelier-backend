# Atelier 테이블 관계와 삭제 정책

[기본 스키마](../docker/mysql/init/01-schema.sql)와 [대회·작업실·전시 스키마](../docker/mysql/init/02-community.sql)에 정의된 서비스 테이블 16개를 기준으로 한다.
로컬 초기화 이력인 atelier_demo_version은 서비스 데이터에 포함하지 않는다.

## 게시글과 고객지원

| 테이블 | 연결되는 행 | 제약과 삭제 동작 |
|---|---|---|
| member | 작성자와 참여자 | 회원 도메인이 관리한다. 콘텐츠 정리 대상에서 제외한다. |
| general_post | member_id → member | 직접 삭제한 지 30일이 지나면 영구 삭제한다. |
| comment | general_post_id → general_post, member_id → member | 직접 삭제 후 30일 또는 부모 게시글 영구 삭제 시 제거한다. |
| general_post_like | general_post_id → general_post, member_id → member | 회원과 게시글 조합은 유일하다. 좋아요 취소 또는 부모 영구 삭제 시 제거한다. |
| comment_like | comment_id → comment, member_id → member | 회원과 댓글 조합은 유일하다. 좋아요 취소 또는 부모 영구 삭제 시 제거한다. |
| notice | member_id → member | 고정 순서는 1~3 사이의 유일한 값 또는 NULL이다. 소프트 삭제할 때 고정을 해제한다. |
| faq | member_id → member | 공지와 FAQ는 작성자 탈퇴 후에도 표시하며 직접 삭제한 지 30일이 지나면 제거한다. |
| upload_file | member_id → member | target_type과 target_id로 소유 콘텐츠를 찾는다. 이 두 열에는 외래 키가 없다. |

## 대회와 공동 활동

| 테이블 | 기본 키 | 관계 |
|---|---|---|
| contest | id | 기간이 있는 대회와 그림 주제를 저장한다. |
| contest_entry | contest_id, post_id | contest와 general_post를 연결한다. 같은 대회에 같은 작품을 두 번 제출할 수 없다. |
| studio | id | 작업실 소개, 지역, 모임 정보를 저장한다. |
| studio_member | studio_id, member_id | studio와 member의 가입 관계다. 탈퇴 시 해당 관계를 제거한다. |
| studio_message | id | studio_id와 member_id로 대화방과 작성자를 참조한다. 가입 관계가 사라져도 이전 메시지는 남는다. |
| studio_work | studio_id, post_id | studio와 general_post를 연결하고 표시 순서를 저장한다. |
| exhibition | id | 전시 소개와 전시 기간을 저장한다. |
| exhibition_work | exhibition_id, post_id | exhibition과 general_post를 연결하고 표시 순서를 저장한다. |

위 연결 테이블의 외래 키는 ON DELETE CASCADE를 사용한다. 게시글 소프트 삭제 직후에는 조회에서 제외하고, 영구 삭제 시 참가·갤러리 연결도 함께 제거한다. 대회·작업실·전시 자체는 유지한다.

## 파일 정리

- general_post에는 GENERAL_POST_IMAGE, notice에는 NOTICE_IMAGE와 NOTICE_ATTACHMENT가 연결된다. 같은 숫자 ID라도 종류가 다르면 별개의 파일이다.
- 수정에서 제외한 파일과 영구 삭제 대상의 파일은 DB 트랜잭션에서 메타데이터를 제거하고 커밋 성공 후 디스크에서 지운다. 롤백한 수정은 기존 파일을 유지한다.
- target_id가 NULL인 미연결 업로드는 24시간 경과 후 매일 03시 15분에 정리한다. 삭제 콘텐츠는 매일 03시 30분에 한국 시간으로 처리한다.
- [API 명세와 실행 설정](community-api.md)
