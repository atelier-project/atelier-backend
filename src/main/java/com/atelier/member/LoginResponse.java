package com.atelier.member;

public record LoginResponse(long id, String nickname, String role) {

    public static LoginResponse from(Member m) {
        return new LoginResponse(m.getId(), m.getNickname(), m.getRole());
    }
}
