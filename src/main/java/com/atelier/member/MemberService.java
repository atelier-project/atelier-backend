package com.atelier.member;

import com.atelier.common.ApiException;
import com.atelier.common.Validators;
import com.atelier.file.FileStorage;
import com.atelier.file.StoredFile;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.Period;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberMapper memberMapper;
    private final VerificationService verificationService;
    private final PasswordEncoder passwordEncoder;
    private final FileStorage fileStorage;

    @Transactional
    public long signup(SignupRequest request) {
        String phone = Validators.normalizePhone(request.phone());
        String email = Validators.normalizeEmail(request.email());
        Validators.password(request.password());
        String nickname = Validators.nickname(request.nickname());
        String name = Validators.name(request.name());

        LocalDate birthDate = request.birthDate();
        if (birthDate == null || birthDate.isAfter(LocalDate.now())) {
            throw ApiException.badRequest("생년월일을 올바르게 입력해주세요");
        }
        if (Period.between(birthDate, LocalDate.now()).getYears() < 14) {
            throw ApiException.badRequest("만 14세 미만은 가입할 수 없습니다");
        }
        if (!Boolean.TRUE.equals(request.agreedToTerms())) {
            throw ApiException.badRequest("이용약관과 개인정보 수집에 동의해주세요");
        }

        if (memberMapper.countByPhone(phone, null) > 0) {
            throw ApiException.conflict("이미 사용 중인 휴대폰 번호입니다");
        }
        if (memberMapper.countByEmail(email, null) > 0) {
            throw ApiException.conflict("이미 사용 중인 이메일입니다");
        }
        if (memberMapper.countByNickname(nickname, null) > 0) {
            throw ApiException.conflict("이미 사용 중인 닉네임입니다");
        }
        verificationService.requireVerified(VerificationType.PHONE, phone);
        verificationService.requireVerified(VerificationType.EMAIL, email);

        Member member = new Member();
        member.setPhone(phone);
        member.setEmail(email);
        member.setPassword(passwordEncoder.encode(request.password()));
        member.setBirthDate(birthDate);
        member.setName(name);
        member.setNickname(nickname);
        try {
            memberMapper.insert(member);
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("이미 사용 중인 정보가 있습니다");
        }
        verificationService.consume(VerificationType.PHONE, phone);
        verificationService.consume(VerificationType.EMAIL, email);
        return member.getId();
    }

    public Member getAlive(long memberId) {
        Member member = memberMapper.findAliveById(memberId);
        if (member == null) {
            throw ApiException.unauthorized("로그인이 필요합니다");
        }
        return member;
    }

    /** 삭제되지 않은 회원(없으면 null). */
    public Member findAlive(long memberId) {
        return memberMapper.findAliveById(memberId);
    }

    public Member getAliveByNickname(String nickname) {
        Member member = memberMapper.findAliveByNickname(nickname);
        if (member == null) {
            throw ApiException.invalidPage();
        }
        return member;
    }

    /** 회원 탈퇴(소프트 삭제). 30일 안에 로그인하면 복구할 수 있다. */
    @Transactional
    public void withdraw(long memberId, String password) {
        Member member = getAlive(memberId);
        checkPassword(member, password);
        memberMapper.softDelete(memberId);
    }

    public void checkPassword(Member member, String password) {
        if (password == null || !passwordEncoder.matches(password, member.getPassword())) {
            throw ApiException.badRequest("비밀번호가 일치하지 않습니다");
        }
    }

    @Transactional
    public void updateProfile(long memberId, String nickname, MultipartFile image, boolean deleteImage) {
        Member member = getAlive(memberId);
        String newNickname = Validators.nickname(nickname);
        if (memberMapper.countByNickname(newNickname, memberId) > 0) {
            throw ApiException.conflict("이미 사용 중인 닉네임입니다");
        }
        String newPath = member.getProfileImagePath();
        String oldPath = null;
        String uploadedPath = null;
        if (image != null && !image.isEmpty()) {
            StoredFile stored = fileStorage.store(image, FileStorage.IMAGE_EXT);
            newPath = stored.storedPath();
            uploadedPath = newPath;
            oldPath = member.getProfileImagePath();
        } else if (deleteImage) {
            newPath = null;
            oldPath = member.getProfileImagePath();
        }
        try {
            memberMapper.updateProfile(memberId, newNickname, newPath);
        } catch (DuplicateKeyException e) {
            fileStorage.delete(uploadedPath);
            throw ApiException.conflict("이미 사용 중인 닉네임입니다");
        }
        fileStorage.delete(oldPath);
    }

    /** 이름 · 휴대폰 · 이메일 · 새 비밀번호 중 보낸 항목만 변경한다. */
    @Transactional
    public void updateInfo(long memberId, UpdateMemberRequest request) {
        Member member = getAlive(memberId);
        Member patch = new Member();
        patch.setId(memberId);

        if (request.name() != null) {
            patch.setName(Validators.name(request.name()));
        }
        if (request.newPassword() != null) {
            Validators.password(request.newPassword());
            patch.setPassword(passwordEncoder.encode(request.newPassword()));
        }
        String newPhone = null;
        if (request.phone() != null) {
            newPhone = Validators.normalizePhone(request.phone());
            if (!newPhone.equals(member.getPhone())) {
                if (memberMapper.countByPhone(newPhone, memberId) > 0) {
                    throw ApiException.conflict("이미 사용 중인 휴대폰 번호입니다");
                }
                verificationService.requireVerified(VerificationType.PHONE, newPhone);
                patch.setPhone(newPhone);
            } else {
                newPhone = null;
            }
        }
        String newEmail = null;
        if (request.email() != null) {
            newEmail = Validators.normalizeEmail(request.email());
            if (!newEmail.equals(member.getEmail())) {
                if (memberMapper.countByEmail(newEmail, memberId) > 0) {
                    throw ApiException.conflict("이미 사용 중인 이메일입니다");
                }
                verificationService.requireVerified(VerificationType.EMAIL, newEmail);
                patch.setEmail(newEmail);
            } else {
                newEmail = null;
            }
        }
        try {
            memberMapper.updateInfo(patch);
        } catch (DuplicateKeyException e) {
            throw ApiException.conflict("이미 사용 중인 정보가 있습니다");
        }
        if (patch.getPhone() != null) {
            verificationService.consume(VerificationType.PHONE, patch.getPhone());
        }
        if (patch.getEmail() != null) {
            verificationService.consume(VerificationType.EMAIL, patch.getEmail());
        }
    }
}
