package com.atelier.community;

import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/** 마이페이지의 댓글·좋아요 목록과 회원 프로필의 작품 목록. */
@RestController
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberPostController {
    private final RequestMember members;
    private final PostSearch posts;
    private final CommunityAccess access;
    private final CommentService comments;

    record MyComment(String id, String content, LocalDateTime createdAt, String postId, String postTitle) {}

    @GetMapping("/members/me/comments")
    public List<MyComment> myComments(Principal principal, @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return comments.mine(members.require(principal), page, size).stream()
                .map(c -> new MyComment(Long.toString(c.id()), c.content(), c.createdAt(),
                        Long.toString(c.postId()), c.postTitle()))
                .toList();
    }

    @GetMapping("/members/me/liked-posts")
    public List<ScreenResponse.Artwork> liked(Principal principal, @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "24") int size) {
        long user = members.require(principal);
        return posts.gallery(PostSearch.Gallery.LIKED, user, user, page, size);
    }

    @GetMapping("/members/{nickname}/posts")
    public List<ScreenResponse.Artwork> byMember(@PathVariable String nickname, Principal principal,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "24") int size) {
        return posts.gallery(PostSearch.Gallery.MEMBER, access.activeMemberId(nickname), members.viewer(principal),
                page, size);
    }
}
