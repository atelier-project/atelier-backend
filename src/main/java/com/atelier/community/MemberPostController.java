package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/** 마이페이지의 좋아요 목록과 회원 프로필의 작품 목록. */
@RestController
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberPostController {
    private final RequestMember members;
    private final PostSearch posts;
    private final CommunityAccess access;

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
