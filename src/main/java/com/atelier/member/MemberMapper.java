package com.atelier.member;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface MemberMapper {

    void insert(Member member);

    Member findById(@Param("id") long id);

    Member findByIdForUpdate(@Param("id") long id);

    Member findAliveById(@Param("id") long id);

    Member findAliveByNickname(@Param("nickname") String nickname);

    Member findByNickname(@Param("nickname") String nickname);

    Member findByEmail(@Param("email") String email);

    Member findByPhone(@Param("phone") String phone);

    int countByNickname(@Param("nickname") String nickname, @Param("excludeId") Long excludeId);

    int countByEmail(@Param("email") String email, @Param("excludeId") Long excludeId);

    int countByPhone(@Param("phone") String phone, @Param("excludeId") Long excludeId);

    void updateLoginState(@Param("id") long id, @Param("failCount") int failCount,
                          @Param("lockedUntil") LocalDateTime lockedUntil);

    void updateProfile(@Param("id") long id, @Param("nickname") String nickname,
                       @Param("profileImagePath") String profileImagePath);

    /** null이 아닌 필드(name, phone, email, password)만 변경한다. */
    void updateInfo(Member patch);

    /** 비밀번호를 바꾸고 로그인 실패 횟수 · 잠금을 해제한다. */
    void resetPassword(@Param("id") long id, @Param("password") String password);

    void softDelete(@Param("id") long id);

    void restore(@Param("id") long id);

    /** 개인정보를 지우고 계정 행만 남긴다(같은 번호 · 이메일 · 닉네임으로 재가입 가능). */
    void purge(@Param("id") long id);

    List<Member> findPurgeTargets(@Param("cutoff") LocalDateTime cutoff);
}
