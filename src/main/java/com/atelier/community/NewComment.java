package com.atelier.community;

import java.time.LocalDateTime;

class NewComment {
    Long id;
    final long postId;
    final long memberId;
    final String content;
    final LocalDateTime now;

    NewComment(long postId, long memberId, String content, LocalDateTime now) {
        this.postId = postId;
        this.memberId = memberId;
        this.content = content;
        this.now = now;
    }
}
