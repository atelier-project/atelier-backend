package com.atelier.community;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
class GeneralPost {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    long memberId;
    String title;
    String content;
    @Column(updatable = false)
    int viewCount;
    LocalDateTime createdAt;
    LocalDateTime updatedAt;
    LocalDateTime deletedAt;
}
