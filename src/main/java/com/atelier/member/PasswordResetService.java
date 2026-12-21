package com.atelier.member;

import com.atelier.common.ApiException;
import com.atelier.common.Validators;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 비밀번호 재설정 링크(30분 유효 · 1회용). 새 링크를 보내면 이전 링크는 무효. v1은 서버 메모리에 저장. */
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final Duration TTL = Duration.ofMinutes(30);

    private record Entry(long memberId, LocalDateTime expiresAt) {
    }

    private final Map<String, Entry> tokens = new ConcurrentHashMap<>();
    private final Map<Long, String> latestTokenByMember = new ConcurrentHashMap<>();

    private final AuthService authService;
    private final MemberMapper memberMapper;
    private final PasswordEncoder passwordEncoder;
    private final NotificationSender notificationSender;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public void request(String loginId) {
        Member member = authService.findByLoginId(loginId);
        if (member == null || member.getDeletedAt() != null) {
            throw ApiException.notFound("계정을 찾을 수 없습니다");
        }
        String token = UUID.randomUUID().toString();
        String previous = latestTokenByMember.put(member.getId(), token);
        if (previous != null) {
            tokens.remove(previous);
        }
        tokens.put(token, new Entry(member.getId(), LocalDateTime.now().plus(TTL)));
        notificationSender.sendPasswordResetLink(member.getEmail(), frontendUrl + "/reset-password?token=" + token);
    }

    @Transactional
    public void confirm(String token, String newPassword) {
        Validators.password(newPassword);
        Entry entry = token == null ? null : tokens.remove(token);
        if (entry == null || entry.expiresAt().isBefore(LocalDateTime.now())) {
            throw ApiException.badRequest("유효하지 않거나 만료된 링크입니다");
        }
        latestTokenByMember.remove(entry.memberId(), token);
        Member member = memberMapper.findAliveById(entry.memberId());
        if (member == null) {
            throw ApiException.notFound("계정을 찾을 수 없습니다");
        }
        // 재설정 완료 시 로그인 잠금도 함께 해제된다.
        memberMapper.resetPassword(member.getId(), passwordEncoder.encode(newPassword));
    }

    @Scheduled(fixedDelay = 3_600_000)
    public void evictExpired() {
        LocalDateTime now = LocalDateTime.now();
        tokens.entrySet().removeIf(e -> {
            boolean expired = e.getValue().expiresAt().isBefore(now);
            if (expired) {
                latestTokenByMember.remove(e.getValue().memberId(), e.getKey());
            }
            return expired;
        });
    }
}
