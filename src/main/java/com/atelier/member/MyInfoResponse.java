package com.atelier.member;

import java.time.LocalDate;

public record MyInfoResponse(long id, String nickname, String name, String email, String phone,
                             LocalDate birthDate, String profileImageUrl, String role) {

    public static MyInfoResponse from(Member m) {
        return new MyInfoResponse(m.getId(), m.getNickname(), m.getName(), m.getEmail(), m.getPhone(),
                m.getBirthDate(), m.profileImageUrl(), m.getRole());
    }
}
