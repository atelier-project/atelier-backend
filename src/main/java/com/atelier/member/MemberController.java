package com.atelier.member;

import com.atelier.comment.CommentService;
import com.atelier.comment.MyCommentItem;
import com.atelier.common.ApiException;
import com.atelier.common.Auth;
import com.atelier.common.LoginMember;
import com.atelier.common.SliceResponse;
import com.atelier.file.FileStorage;
import com.atelier.post.PostListItem;
import com.atelier.post.PostService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private static final String REAUTH_KEY = "reauthUntil";
    private static final Duration REAUTH_TTL = Duration.ofMinutes(10);

    private final MemberService memberService;
    private final PostService postService;
    private final CommentService commentService;
    private final FileStorage fileStorage;

    @PostMapping
    public ResponseEntity<Map<String, Long>> signup(@RequestBody SignupRequest body) {
        long id = memberService.signup(body);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    // ---------- 내 정보 ----------

    @GetMapping("/me")
    public MyInfoResponse me(@Auth LoginMember member) {
        return MyInfoResponse.from(memberService.getAlive(member.id()));
    }

    /** 탈퇴(소프트 삭제). 비밀번호 확인 후 로그아웃 처리한다. */
    @DeleteMapping("/me")
    public ResponseEntity<Void> withdraw(@Auth LoginMember member, @RequestBody PasswordRequest body,
                                         HttpServletRequest request) {
        memberService.withdraw(member.id(), body.password());
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    /** 개인정보 변경 진입 시 현재 비밀번호 확인. 일치하면 10분 동안 변경할 수 있다. */
    @PostMapping("/me/password-check")
    public ResponseEntity<Void> checkPassword(@Auth LoginMember member, @RequestBody PasswordRequest body,
                                              HttpServletRequest request) {
        memberService.checkPassword(memberService.getAlive(member.id()), body.password());
        request.getSession(true).setAttribute(REAUTH_KEY, System.currentTimeMillis() + REAUTH_TTL.toMillis());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/me")
    public ResponseEntity<Void> updateInfo(@Auth LoginMember member, @RequestBody UpdateMemberRequest body,
                                           HttpServletRequest request) {
        requireReauth(request.getSession(false));
        memberService.updateInfo(member.id(), body);
        return ResponseEntity.noContent().build();
    }

    @PutMapping(value = "/me/profile", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> updateProfile(@Auth LoginMember member,
                                              @RequestParam(required = false) String nickname,
                                              @RequestParam(name = "image", required = false) MultipartFile image,
                                              @RequestParam(defaultValue = "false") boolean deleteImage) {
        memberService.updateProfile(member.id(), nickname, image, deleteImage);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/liked-posts")
    public SliceResponse<PostListItem> likedPosts(@Auth LoginMember member,
                                                  @RequestParam(required = false) Long cursor) {
        return postService.listLiked(member.id(), cursor);
    }

    @GetMapping("/me/comments")
    public SliceResponse<MyCommentItem> myComments(@Auth LoginMember member,
                                                   @RequestParam(required = false) Long cursor) {
        return commentService.listMine(member.id(), cursor);
    }

    // ---------- 프로필 조회(누구나) ----------

    @GetMapping("/{nickname}")
    public ProfileResponse profile(@PathVariable String nickname) {
        return ProfileResponse.from(memberService.getAliveByNickname(nickname));
    }

    @GetMapping("/{nickname}/posts")
    public SliceResponse<PostListItem> posts(@PathVariable String nickname,
                                             @RequestParam(required = false) Long cursor,
                                             @Auth(required = false) LoginMember viewer) {
        return postService.listByMember(nickname, cursor, viewer);
    }

    @GetMapping("/{id}/profile-image")
    public ResponseEntity<Resource> profileImage(@PathVariable long id) {
        Member member = memberService.findAlive(id);
        if (member == null || member.getProfileImagePath() == null) {
            throw ApiException.invalidPage();
        }
        Resource resource = fileStorage.load(member.getProfileImagePath());
        if (resource == null) {
            throw ApiException.invalidPage();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(FileStorage.contentTypeOfPath(member.getProfileImagePath())))
                .header("X-Content-Type-Options", "nosniff")
                .body(resource);
    }

    private static void requireReauth(HttpSession session) {
        Long until = session == null ? null : (Long) session.getAttribute(REAUTH_KEY);
        if (until == null || until < System.currentTimeMillis()) {
            throw ApiException.forbidden("현재 비밀번호를 다시 확인해주세요");
        }
    }
}
