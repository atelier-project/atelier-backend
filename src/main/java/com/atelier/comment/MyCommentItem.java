package com.atelier.comment;

import java.time.LocalDateTime;

public record MyCommentItem(long id, String content, LocalDateTime createdAt, long postId, String postTitle) {

    public static MyCommentItem from(CommentRow r) {
        return new MyCommentItem(r.getId(), r.getContent(), r.getCreatedAt(), r.getPostId(), r.getPostTitle());
    }
}
