package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
class LikeService {
    private final JdbcClient db;
    private final CommunityAccess access;
    private final CommentService comments;

    void setPostLike(Long authenticatedId, long postId, boolean liked) {
        var actor = access.activeMember(authenticatedId);
        access.visiblePost(postId);
        if (liked) {
            var now = PostService.now();
            db.sql("""
                    insert into general_post_like(member_id,general_post_id,created_at,updated_at)
                    values(?,?,?,?) on duplicate key update id=id
                    """).params(actor.id(), postId, now, now).update();
        } else {
            db.sql("delete from general_post_like where member_id=? and general_post_id=?")
                    .params(actor.id(), postId).update();
        }
    }

    void setCommentLike(Long authenticatedId, long postId, long commentId, boolean liked) {
        var actor = access.activeMember(authenticatedId);
        comments.owner(postId, commentId);
        if (liked) {
            var now = PostService.now();
            db.sql("""
                    insert into comment_like(member_id,comment_id,created_at,updated_at)
                    values(?,?,?,?) on duplicate key update id=id
                    """).params(actor.id(), commentId, now, now).update();
        } else {
            db.sql("delete from comment_like where member_id=? and comment_id=?")
                    .params(actor.id(), commentId).update();
        }
    }
}
