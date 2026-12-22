package com.atelier.member;

import java.time.LocalDate;

public record SignupRequest(String phone, String email, String password, LocalDate birthDate,
                            String name, String nickname, Boolean agreedToTerms) {
}
