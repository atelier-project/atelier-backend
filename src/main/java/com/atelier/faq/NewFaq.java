package com.atelier.faq;

import java.time.LocalDateTime;

class NewFaq {
    Long id;
    final long memberId;
    final String title;
    final String content;
    final LocalDateTime now;

    NewFaq(long memberId, String title, String content, LocalDateTime now) {
        this.memberId = memberId;
        this.title = title;
        this.content = content;
        this.now = now;
    }
}
