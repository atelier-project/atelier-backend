package com.atelier.community;

import java.time.LocalDateTime;

record PostRow(long id, String title, String content, String genre, long memberId, String nickname, String profileImagePath,
               LocalDateTime createdAt, LocalDateTime updatedAt, int viewCount, long likes, boolean liked,
               long comments) {
}
