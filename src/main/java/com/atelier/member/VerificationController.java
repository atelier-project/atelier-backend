package com.atelier.member;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/verifications")
@RequiredArgsConstructor
public class VerificationController {

    private final VerificationService verificationService;

    /** 휴대폰(SMS) 또는 이메일로 인증 코드 발송. 이미 가입된 번호 · 이메일이면 409. */
    @PostMapping("/send")
    public ResponseEntity<Void> send(@RequestBody VerificationSendRequest body) {
        verificationService.send(body.type(), body.target());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/verify")
    public ResponseEntity<Void> verify(@RequestBody VerificationVerifyRequest body) {
        verificationService.verify(body.type(), body.target(), body.code());
        return ResponseEntity.noContent().build();
    }
}
