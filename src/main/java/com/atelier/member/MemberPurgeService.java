package com.atelier.member;

import com.atelier.file.FileStorage;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** 탈퇴 후 30일이 지난 계정의 개인정보를 삭제한다(계정 행은 남김). */
@Service
@RequiredArgsConstructor
public class MemberPurgeService {

    public static final int RESTORE_DAYS = 30;

    private static final Logger log = LoggerFactory.getLogger(MemberPurgeService.class);

    private final MemberMapper memberMapper;
    private final FileStorage fileStorage;

    public boolean isExpired(Member member) {
        return member.getDeletedAt() != null
                && member.getDeletedAt().plusDays(RESTORE_DAYS).isBefore(LocalDateTime.now());
    }

    /** 복구 가능 기간이 지났으면 개인정보를 삭제하고 true를 돌려준다. */
    @Transactional
    public boolean purgeIfExpired(Member member) {
        if (!isExpired(member)) {
            return false;
        }
        purge(member);
        return true;
    }

    private void purge(Member member) {
        memberMapper.purge(member.getId());
        fileStorage.delete(member.getProfileImagePath());
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purgeExpiredMembers() {
        var targets = memberMapper.findPurgeTargets(LocalDateTime.now().minusDays(RESTORE_DAYS));
        targets.forEach(this::purge);
        if (!targets.isEmpty()) {
            log.info("탈퇴 후 {}일 경과 계정 {}건의 개인정보를 삭제했습니다", RESTORE_DAYS, targets.size());
        }
    }
}
