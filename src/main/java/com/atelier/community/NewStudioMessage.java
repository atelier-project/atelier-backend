package com.atelier.community;

import java.time.LocalDateTime;

class NewStudioMessage {
    Long id;
    final String studioId;
    final long memberId;
    final String content;
    final LocalDateTime now;

    NewStudioMessage(String studioId, long memberId, String content, LocalDateTime now) {
        this.studioId = studioId;
        this.memberId = memberId;
        this.content = content;
        this.now = now;
    }
}
