package com.atelier.notice;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.LocalDateTime;

@Entity
class Notice {
    @Id Long id;
    String title;
    String content;
    Integer pinOrder;
    int viewCount;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
    LocalDateTime deletedAt;
}
