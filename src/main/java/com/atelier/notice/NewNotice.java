package com.atelier.notice;

import java.time.LocalDateTime;

class NewNotice {
    Long id;
    final long memberId;
    final String title;
    final String content;
    final LocalDateTime now;

    NewNotice(long memberId, String title, String content, LocalDateTime now) {
        this.memberId = memberId;
        this.title = title;
        this.content = content;
        this.now = now;
    }
}
