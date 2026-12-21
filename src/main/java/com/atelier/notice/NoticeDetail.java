package com.atelier.notice;

import com.atelier.file.FileInfo;

import java.time.LocalDateTime;
import java.util.List;

/** modifiedAt은 수정된 공지에만 값이 있다. prev/next는 목록 순서 기준(없으면 null). */
public record NoticeDetail(long id, String title, String content, LocalDateTime createdAt,
                           LocalDateTime modifiedAt, int viewCount, boolean pinned, List<FileInfo> files,
                           NoticeLink prev, NoticeLink next) {
}
