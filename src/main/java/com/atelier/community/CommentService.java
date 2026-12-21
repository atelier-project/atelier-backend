package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
@Transactional
class CommentService {
    private final JdbcClient db;
    private final CommunityAccess access;

    record Reply(long id, long authorId, String nickname, String profileImagePath, String content,
                 LocalDateTime createdAt, LocalDateTime updatedAt, long likes, boolean liked) {}

    @Transactional(readOnly = true)
    List<Reply> list(long postId, Long viewer, int page, boolean popular) {
        if (page < 0 || page > Integer.MAX_VALUE / 20) throw new ResponseStatusException(BAD_REQUEST);
        access.visiblePost(postId);
        return db.sql("""
                select c.id, c.member_id as authorId, m.nickname, m.profile_image_path as profileImagePath,
                       c.content, c.created_at as createdAt, c.updated_at as updatedAt,
                       count(a.id) as likes, coalesce(max(a.id=:viewer),0) as liked
                from comment c join member m on m.id=c.member_id
                left join comment_like l on l.comment_id=c.id
                left join member a on a.id=l.member_id and a.deleted_at is null
                where c.general_post_id=:post and c.deleted_at is null and m.deleted_at is null
                group by c.id, m.id order by
                """ + (popular ? "likes desc, " : "") + "c.created_at desc, c.id desc limit 20 offset :offset")
                .param("viewer", viewer).param("post", postId).param("offset", page * 20)
                .query(Reply.class).list();
    }

    long owner(long postId, long commentId) {
        access.visiblePost(postId);
        return db.sql("""
                select c.member_id from comment c join member m on c.member_id=m.id
                where c.id=? and c.general_post_id=? and c.deleted_at is null and m.deleted_at is null
                """).params(commentId, postId).query(Long.class).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    long save(Long authenticatedId, long postId, Long commentId, String content) {
        var actor = access.activeMember(authenticatedId);
        if (content == null || content.isBlank() || content.length() > 1000) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        var now = PostService.now();
        if (commentId == null) {
            access.visiblePost(postId);
            var key = new GeneratedKeyHolder();
            db.sql("""
                    insert into comment(general_post_id,member_id,content,created_at,updated_at)
                    values(?,?,?,?,?)
                    """).params(postId, actor.id(), content.strip(), now, now).update(key);
            return key.getKey().longValue();
        }
        actor.requireOwner(owner(postId, commentId), false);
        db.sql("update comment set content=?, updated_at=? where id=? and deleted_at is null")
                .params(content.strip(), now, commentId).update();
        return commentId;
    }

    void delete(Long authenticatedId, long postId, long commentId) {
        var actor = access.activeMember(authenticatedId);
        actor.requireOwner(owner(postId, commentId), true);
        db.sql("update comment set deleted_at=? where id=? and deleted_at is null")
                .params(PostService.now(), commentId).update();
    }
}
