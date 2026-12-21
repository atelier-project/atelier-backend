package com.atelier.notice;

import java.time.LocalDateTime;

public record NoticeListItem(long id, Long number, String title, LocalDateTime createdAt, int viewCount,
                             boolean pinned, boolean hasAttachment) {

    public static NoticeListItem from(NoticeRow r) {
        return new NoticeListItem(r.getId(), r.getSeq(), r.getTitle(), r.getCreatedAt(), r.getViewCount(),
                r.getPinOrder() != null, Boolean.TRUE.equals(r.getHasAttachment()));
    }
}
