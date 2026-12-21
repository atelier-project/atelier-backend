package com.atelier.member;

public record VerificationVerifyRequest(VerificationType type, String target, String code) {
}
