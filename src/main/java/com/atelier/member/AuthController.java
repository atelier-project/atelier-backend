package com.atelier.member;

import com.atelier.common.Auth;
import com.atelier.common.LoginMember;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final MemberService memberService;
    private final PasswordResetService passwordResetService;

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest body, HttpServletRequest request) {
        Member member = authService.login(body.identifier(), body.password());
        startSession(request, member);
        return AuthResponse.from(member);
    }

    /** 탈퇴 후 30일 안의 계정 복구(비밀번호 일치 필요) 후 로그인. */
    @PostMapping("/restore")
    public AuthResponse restore(@RequestBody LoginRequest body, HttpServletRequest request) {
        Member member = authService.restore(body.identifier(), body.password());
        startSession(request, member);
        return AuthResponse.from(member);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Auth LoginMember member, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public AuthResponse me(@Auth LoginMember member) {
        return AuthResponse.from(memberService.getAlive(member.id()));
    }

    @PostMapping("/password-resets")
    public ResponseEntity<Void> requestPasswordReset(@RequestBody PasswordResetRequest body) {
        passwordResetService.request(body.email());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/password-resets/confirm")
    public ResponseEntity<Void> confirmPasswordReset(@RequestBody PasswordResetConfirmRequest body) {
        passwordResetService.confirm(body.token(), body.password());
        return ResponseEntity.noContent().build();
    }

    /** 세션 고정 공격을 막기 위해 기존 세션을 버리고 새 세션을 만든다. 브라우저 종료 시 로그아웃(세션 쿠키). */
    private void startSession(HttpServletRequest request, Member member) {
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        request.getSession(true).setAttribute(LoginMember.SESSION_KEY,
                new LoginMember(member.getId(), member.getRole()));
    }
}
