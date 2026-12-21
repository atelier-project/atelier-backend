package com.atelier.post;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** 게시물 조회 행(목록 · 상세 공용). 조회 쿼리에 따라 채워지는 필드가 다르다. */
@Getter
@Setter
@NoArgsConstructor
public class PostRow {
    private Long id;
    private Long memberId;
    private String title;
    private String content;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean edited;
    private String authorNickname;
    private String authorProfileImagePath;
    private Integer likeCount;
    private Boolean liked;
    private Long thumbnailFileId;
    private Integer imageCount;
    /** 무한 스크롤 커서(목록 정렬 기준 id). */
    private Long cursorId;
}
