package com.atelier.member;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class Member {
    private Long id;
    private String nickname;
    private String email;
    private String phone;
    private String password;
    private String name;
    private LocalDate birthDate;
    private String profileImagePath;
    private String role;
    private Integer loginFailCount;
    private LocalDateTime lockedUntil;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    /** 프로필 사진이 없으면 null(화면에서 기본 이미지 표시). */
    public static String profileImageUrl(Long memberId, String profileImagePath) {
        return profileImagePath == null ? null : "/api/members/" + memberId + "/profile-image";
    }

    public String profileImageUrl() {
        return profileImageUrl(id, profileImagePath);
    }
}
