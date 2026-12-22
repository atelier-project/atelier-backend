package com.atelier.community;

import java.time.LocalDateTime;

class GeneralPost {
    Long id;
    long memberId;
    String title;
    String content;
    int viewCount;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
    LocalDateTime deletedAt;
}
