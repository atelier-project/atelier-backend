package com.atelier.member;

import com.atelier.common.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_FAIL_COUNT = 5;
    private static final int LOCK_MINUTES = 10;
    private static final String MISMATCH = "로그인 정보가 일치하지 않습니다";

    private final MemberMapper memberMapper;
    private final PasswordEncoder passwordEncoder;
    private final MemberPurgeService purgeService;

    /**
     * 실패 횟수 · 잠금 갱신이 예외 때문에 롤백되지 않도록 noRollbackFor를 지정한다.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public Member login(String loginId, String password) {
        Member member = authenticate(loginId, password);
        if (member.getDeletedAt() != null) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "탈퇴한 계정입니다. 복구하시겠습니까?",
                    Map.of("code", "DELETED_ACCOUNT",
                            "restorableUntil", member.getDeletedAt().plusDays(MemberPurgeService.RESTORE_DAYS)));
        }
        return member;
    }

    /** 탈퇴 후 30일 안의 계정을 복구한다(비밀번호 일치 필요). */
    @Transactional(noRollbackFor = ApiException.class)
    public Member restore(String loginId, String password) {
        Member member = authenticate(loginId, password);
        if (member.getDeletedAt() == null) {
            throw ApiException.badRequest("탈퇴한 계정이 아닙니다");
        }
        memberMapper.restore(member.getId());
        member.setDeletedAt(null);
        return member;
    }

    /** 휴대폰 번호 · 이메일 · 닉네임 중 하나로 계정을 찾는다(없거나 개인정보가 삭제됐으면 null). */
    @Transactional
    public Member findByLoginId(String loginId) {
        if (loginId == null || loginId.isBlank()) {
            return null;
        }
        String value = loginId.strip();
        Member found;
        if (value.contains("@")) {
            found = memberMapper.findByEmail(value.toLowerCase());
        } else {
            found = null;
            String digits = value.replaceAll("[\\s-]", "");
            if (digits.matches("\\d+")) {
                found = memberMapper.findByPhone(digits);
            }
            if (found == null) {
                found = memberMapper.findByNickname(value);
            }
        }
        if (found == null || purgeService.purgeIfExpired(found)) {
            return null;
        }
        return found;
    }

    private Member authenticate(String loginId, String password) {
        Member found = findByLoginId(loginId);
        if (found == null) {
            throw ApiException.unauthorized(MISMATCH);
        }
        // 실패 횟수는 계정 기준으로 합산하므로 행을 잠그고 읽는다.
        Member member = memberMapper.findByIdForUpdate(found.getId());
        LocalDateTime now = LocalDateTime.now();

        if (member.getLockedUntil() != null && member.getLockedUntil().isAfter(now)) {
            long minutes = (long) Math.ceil(Duration.between(now, member.getLockedUntil()).toSeconds() / 60.0);
            throw new ApiException(HttpStatus.LOCKED, minutes + "분 후 다시 시도해주세요");
        }
        if (password == null || !passwordEncoder.matches(password, member.getPassword())) {
            int failCount = member.getLoginFailCount() + 1;
            if (failCount >= MAX_FAIL_COUNT) {
                memberMapper.updateLoginState(member.getId(), 0, now.plusMinutes(LOCK_MINUTES));
            } else {
                memberMapper.updateLoginState(member.getId(), failCount, null);
            }
            throw ApiException.unauthorized(MISMATCH);
        }
        if (member.getLoginFailCount() > 0 || member.getLockedUntil() != null) {
            memberMapper.updateLoginState(member.getId(), 0, null);
        }
        return member;
    }
}
