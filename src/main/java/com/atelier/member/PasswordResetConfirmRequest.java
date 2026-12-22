package com.atelier.member;

public record PasswordResetConfirmRequest(String token, String password) {
}
