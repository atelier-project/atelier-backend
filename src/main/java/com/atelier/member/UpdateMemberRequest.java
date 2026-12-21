package com.atelier.member;

/** 보낸 항목만 변경한다. 휴대폰 · 이메일은 먼저 인증 코드 확인을 마쳐야 한다. */
public record UpdateMemberRequest(String name, String phone, String email, String newPassword) {
}
