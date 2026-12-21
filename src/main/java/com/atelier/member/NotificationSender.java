package com.atelier.member;

/** 인증 코드 · 재설정 링크 발송. 실제 SMS/메일 연동 대신 로그로 대체한 구현을 사용한다. */
public interface NotificationSender {

    void sendCode(VerificationType type, String target, String code);

    void sendPasswordResetLink(String email, String link);
}
