package com.atelier.comment;

import com.atelier.member.Member;

import java.time.LocalDateTime;

public record CommentItem(long id, String authorNickname, String authorProfileImageUrl, String content,
                          LocalDateTime createdAt, boolean edited, int likeCount, boolean liked, boolean mine) {

    public static CommentItem of(CommentRow r, Long viewerId) {
        return new CommentItem(r.getId(), r.getAuthorNickname(),
                Member.profileImageUrl(r.getMemberId(), r.getAuthorProfileImagePath()), r.getContent(),
                r.getCreatedAt(), Boolean.TRUE.equals(r.getEdited()), r.getLikeCount(),
                Boolean.TRUE.equals(r.getLiked()), viewerId != null && viewerId.equals(r.getMemberId()));
    }
}
