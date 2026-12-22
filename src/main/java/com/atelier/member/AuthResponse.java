package com.atelier.member;

/** 프론트의 Member 타입에 맞춘 로그인 응답. 화면에 보이는 이름은 닉네임이다. */
public record AuthResponse(Summary member) {
    public record Summary(String id, String name, String bio) {
    }

    public static AuthResponse from(Member member) {
        return new AuthResponse(new Summary(Long.toString(member.getId()), member.getNickname(), ""));
    }
}
