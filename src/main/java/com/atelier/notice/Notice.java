package com.atelier.notice;

import java.time.LocalDateTime;

class Notice {
    Long id;
    String title;
    String content;
    Integer pinOrder;
    int viewCount;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
    LocalDateTime deletedAt;
}
