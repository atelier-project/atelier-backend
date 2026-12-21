package com.atelier.common;

public record LoginMember(long id, String role) {

    public static final String SESSION_KEY = "loginMember";

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public void requireAdmin() {
        if (!isAdmin()) {
            throw ApiException.forbidden("관리자만 가능합니다");
        }
    }
}
