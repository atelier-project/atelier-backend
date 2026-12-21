package com.atelier.member;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LogNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(LogNotificationSender.class);

    @Override
    public void sendCode(VerificationType type, String target, String code) {
        log.info("[인증 코드 발송] {} {} -> {}", type, target, code);
    }

    @Override
    public void sendPasswordResetLink(String email, String link) {
        log.info("[비밀번호 재설정 링크 발송] {} -> {}", email, link);
    }
}
