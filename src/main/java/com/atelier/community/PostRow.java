package com.atelier.community;

import java.time.LocalDateTime;

record PostRow(long id, String title, String content, long memberId, String nickname, String profileImagePath,
               LocalDateTime createdAt, LocalDateTime updatedAt, int viewCount, long likes, boolean liked,
               long comments) {
}
