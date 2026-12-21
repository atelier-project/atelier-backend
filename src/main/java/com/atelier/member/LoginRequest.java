package com.atelier.member;

/** 로그인 · 탈퇴 계정 복구 공용. loginId는 휴대폰 번호 · 이메일 · 닉네임 중 하나. */
public record LoginRequest(String loginId, String password) {
}
