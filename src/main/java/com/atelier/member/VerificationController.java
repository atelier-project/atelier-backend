package com.atelier.member;

import com.atelier.common.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/verifications")
@RequiredArgsConstructor
public class VerificationController {

    private final VerificationService verificationService;

    /** 휴대폰(SMS) 또는 이메일로 인증 코드 발송. 이미 가입된 번호 · 이메일이면 409. */
    @PostMapping("/{channel}")
    public ResponseEntity<Void> send(@PathVariable String channel, @RequestBody VerificationSendRequest body) {
        verificationService.send(type(channel), body.value());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{channel}/verify")
    public ResponseEntity<Void> verify(@PathVariable String channel, @RequestBody VerificationVerifyRequest body) {
        verificationService.verify(type(channel), body.value(), body.code());
        return ResponseEntity.noContent().build();
    }

    private static VerificationType type(String channel) {
        return switch (channel) {
            case "phone" -> VerificationType.PHONE;
            case "email" -> VerificationType.EMAIL;
            default -> throw ApiException.invalidPage();
        };
    }
}
