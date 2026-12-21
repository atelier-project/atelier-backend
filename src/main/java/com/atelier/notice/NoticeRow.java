package com.atelier.notice;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class NoticeRow {
    private Long id;
    private Long memberId;
    private String title;
    private String content;
    private Integer pinOrder;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    /** 일반 공지 번호(오래된 공지가 1번). 고정 공지는 null. */
    private Long seq;
    private Boolean hasAttachment;
}
