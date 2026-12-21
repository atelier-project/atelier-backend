package com.atelier.member;

import com.atelier.common.ApiException;
import com.atelier.common.Validators;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 휴대폰 · 이메일 인증 코드. v1은 서버 메모리에 저장한다(Redis는 이후 버전).
 * 코드 3분 유효 · 재발송 1분에 1번, 하루 5번 · 새 코드 발송 시 이전 코드 무효.
 */
@Service
@RequiredArgsConstructor
public class VerificationService {

    private static final Duration CODE_TTL = Duration.ofMinutes(3);
    private static final Duration VERIFIED_TTL = Duration.ofMinutes(30);
    private static final Duration RESEND_INTERVAL = Duration.ofMinutes(1);
    private static final int DAILY_LIMIT = 5;
    private static final int MAX_ATTEMPTS = 5;

    private static class Issued {
        final String code;
        final LocalDateTime expiresAt;
        final AtomicInteger attempts = new AtomicInteger();

        Issued(String code, LocalDateTime expiresAt) {
            this.code = code;
            this.expiresAt = expiresAt;
        }
    }

    private final Map<String, Issued> issued = new ConcurrentHashMap<>();
    private final Map<String, List<LocalDateTime>> sendHistory = new ConcurrentHashMap<>();
    private final Map<String, LocalDateTime> verified = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    private final MemberMapper memberMapper;
    private final NotificationSender notificationSender;

    public void send(VerificationType type, String rawTarget) {
        String target = normalize(type, rawTarget);
        if (exists(type, target)) {
            throw ApiException.conflict(type == VerificationType.PHONE
                    ? "이미 사용 중인 휴대폰 번호입니다" : "이미 사용 중인 이메일입니다");
        }
        String key = key(type, target);
        LocalDateTime now = LocalDateTime.now();

        List<LocalDateTime> history = sendHistory.computeIfAbsent(key, k -> new ArrayList<>());
        synchronized (history) {
            history.removeIf(t -> t.isBefore(now.minusDays(1)));
            if (!history.isEmpty()) {
                LocalDateTime allowedAt = history.get(history.size() - 1).plus(RESEND_INTERVAL);
                if (allowedAt.isAfter(now)) {
                    long seconds = Duration.between(now, allowedAt).toSeconds() + 1;
                    throw ApiException.tooManyRequests(seconds + "초 후에 다시 요청해주세요");
                }
            }
            if (history.size() >= DAILY_LIMIT) {
                throw ApiException.tooManyRequests("인증 코드는 하루 5번까지만 요청할 수 있습니다");
            }
            history.add(now);
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        issued.put(key, new Issued(code, now.plus(CODE_TTL)));
        verified.remove(key);
        notificationSender.sendCode(type, target, code);
    }

    public void verify(VerificationType type, String rawTarget, String code) {
        String target = normalize(type, rawTarget);
        String key = key(type, target);
        Issued current = issued.get(key);
        if (current == null) {
            throw ApiException.badRequest("인증 코드를 먼저 요청해주세요");
        }
        if (current.expiresAt.isBefore(LocalDateTime.now())) {
            issued.remove(key);
            throw ApiException.badRequest("인증 코드가 만료되었습니다. 다시 요청해주세요");
        }
        if (code == null || !current.code.equals(code.strip())) {
            if (current.attempts.incrementAndGet() >= MAX_ATTEMPTS) {
                issued.remove(key);
                throw ApiException.badRequest("인증 코드를 여러 번 잘못 입력했습니다. 코드를 다시 요청해주세요");
            }
            throw ApiException.badRequest("인증 코드가 일치하지 않습니다");
        }
        issued.remove(key);
        verified.put(key, LocalDateTime.now().plus(VERIFIED_TTL));
    }

    public void requireVerified(VerificationType type, String target) {
        LocalDateTime until = verified.get(key(type, target));
        if (until == null || until.isBefore(LocalDateTime.now())) {
            throw ApiException.badRequest(type == VerificationType.PHONE
                    ? "휴대폰 번호 인증을 완료해주세요" : "이메일 인증을 완료해주세요");
        }
    }

    public void consume(VerificationType type, String target) {
        verified.remove(key(type, target));
    }

    @Scheduled(fixedDelay = 3_600_000)
    public void evictExpired() {
        LocalDateTime now = LocalDateTime.now();
        issued.entrySet().removeIf(e -> e.getValue().expiresAt.isBefore(now));
        verified.entrySet().removeIf(e -> e.getValue().isBefore(now));
        sendHistory.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                e.getValue().removeIf(t -> t.isBefore(now.minusDays(1)));
                return e.getValue().isEmpty();
            }
        });
    }

    private boolean exists(VerificationType type, String target) {
        return type == VerificationType.PHONE
                ? memberMapper.countByPhone(target, null) > 0
                : memberMapper.countByEmail(target, null) > 0;
    }

    private static String normalize(VerificationType type, String target) {
        if (type == null) {
            throw ApiException.badRequest("인증 종류를 선택해주세요");
        }
        return type == VerificationType.PHONE ? Validators.normalizePhone(target) : Validators.normalizeEmail(target);
    }

    private static String key(VerificationType type, String target) {
        return type + ":" + target;
    }
}
