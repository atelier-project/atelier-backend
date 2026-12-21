package com.atelier.post;

import com.atelier.file.FileInfo;
import com.atelier.member.Member;

import java.time.LocalDateTime;
import java.util.List;

public record PostDetail(long id, String title, String content, long authorId, String authorNickname,
                         String authorProfileImageUrl, List<FileInfo> images, int likeCount, int viewCount,
                         boolean liked, boolean edited, boolean mine, LocalDateTime createdAt) {

    public static PostDetail of(PostRow r, List<FileInfo> images, Long viewerId) {
        return new PostDetail(r.getId(), r.getTitle(), r.getContent(), r.getMemberId(), r.getAuthorNickname(),
                Member.profileImageUrl(r.getMemberId(), r.getAuthorProfileImagePath()), images,
                r.getLikeCount(), r.getViewCount(), Boolean.TRUE.equals(r.getLiked()),
                Boolean.TRUE.equals(r.getEdited()), viewerId != null && viewerId.equals(r.getMemberId()),
                r.getCreatedAt());
    }
}
