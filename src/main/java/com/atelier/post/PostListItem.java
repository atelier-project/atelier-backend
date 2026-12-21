package com.atelier.post;

import com.atelier.file.FileInfo;

import java.time.LocalDateTime;

public record PostListItem(long id, String title, String authorNickname, String thumbnailUrl,
                           int imageCount, int likeCount, int viewCount, boolean liked,
                           LocalDateTime createdAt) {

    public static PostListItem from(PostRow r) {
        return new PostListItem(r.getId(), r.getTitle(), r.getAuthorNickname(),
                r.getThumbnailFileId() == null ? null : FileInfo.urlOf(r.getThumbnailFileId()),
                r.getImageCount(), r.getLikeCount(), r.getViewCount(), Boolean.TRUE.equals(r.getLiked()),
                r.getCreatedAt());
    }
}
