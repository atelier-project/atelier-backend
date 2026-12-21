package com.atelier.member;

public record ProfileResponse(long id, String nickname, String profileImageUrl) {

    public static ProfileResponse from(Member m) {
        return new ProfileResponse(m.getId(), m.getNickname(), m.profileImageUrl());
    }
}
