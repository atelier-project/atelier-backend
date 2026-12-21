package com.atelier.common;

import java.util.regex.Pattern;

public final class Validators {

    private static final Pattern PASSWORD = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,64}$");
    private static final Pattern NICKNAME = Pattern.compile("^(?!\\.)(?!.*\\.\\.)(?!.*\\.$)[a-z0-9_.]{3,26}$");
    private static final Pattern PHONE = Pattern.compile("^01[016789]\\d{7,8}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Validators() {
    }

    /** 필수 텍스트. 공백만 있으면 비어있는 것으로 본다. */
    public static String requiredText(String value, String label, int max) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest(label + "을(를) 입력해주세요");
        }
        if (value.length() > max) {
            throw ApiException.badRequest(label + "은(는) 최대 " + max + "자까지 입력할 수 있습니다");
        }
        return value;
    }

    /** 선택 텍스트. 비어있으면 null. */
    public static String optionalText(String value, String label, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.length() > max) {
            throw ApiException.badRequest(label + "은(는) 최대 " + max + "자까지 입력할 수 있습니다");
        }
        return value;
    }

    public static void password(String value) {
        if (value == null || !PASSWORD.matcher(value).matches()) {
            throw ApiException.badRequest("비밀번호는 영문과 숫자를 포함한 8~64자여야 합니다");
        }
    }

    public static String nickname(String value) {
        if (value == null || !NICKNAME.matcher(value).matches()) {
            throw ApiException.badRequest("닉네임은 영문 소문자·숫자·_·.만 사용한 3~26자여야 합니다(.로 시작·끝내거나 .. 연속 불가)");
        }
        if (value.startsWith("deleted_")) {
            throw ApiException.badRequest("사용할 수 없는 닉네임입니다");
        }
        return value;
    }

    public static String name(String value) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("이름을 입력해주세요");
        }
        String trimmed = value.strip();
        if (trimmed.length() > 50) {
            throw ApiException.badRequest("이름은 최대 50자까지 입력할 수 있습니다");
        }
        return trimmed;
    }

    public static String normalizePhone(String value) {
        String digits = value == null ? "" : value.replaceAll("\\D", "");
        if (!PHONE.matcher(digits).matches()) {
            throw ApiException.badRequest("휴대폰 번호 형식이 올바르지 않습니다");
        }
        return digits;
    }

    public static String normalizeEmail(String value) {
        String email = value == null ? "" : value.strip().toLowerCase();
        if (email.length() > 254 || !EMAIL.matcher(email).matches() || email.endsWith("@deleted.invalid")) {
            throw ApiException.badRequest("이메일 형식이 올바르지 않습니다");
        }
        return email;
    }
}
