package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class PostReader {
    private final CommunityAccess access;
    private final JdbcClient db;

    record Image(long id, String name, String url) {}
    record Artwork(long id, String title, String description, long authorId, String nickname,
                   String profileImagePath, LocalDateTime createdAt, LocalDateTime updatedAt,
                   int views, long likes, boolean liked, long comments, List<Image> images) {
        Artwork withView() {
            return new Artwork(id, title, description, authorId, nickname, profileImagePath, createdAt,
                    updatedAt, views + 1, likes, liked, comments, images);
        }
    }

    Artwork detail(long id, Long viewer) {
        return describe(access.visiblePost(id), viewer);
    }

    Artwork describe(GeneralPost post, Long viewer) {
        var images = db.sql("""
                select id, original_name as name, concat('/posts/',target_id,'/images/',id) as url
                from upload_file
                where target_type='GENERAL_POST_IMAGE' and target_id=? order by sort_order,id
                """).param(post.id).query(Image.class).list();
        return db.sql("""
                select m.nickname, m.profile_image_path,
                  (select count(*) from comment c join member a on a.id=c.member_id
                   where c.general_post_id=:post and c.deleted_at is null and a.deleted_at is null) as comments,
                  (select count(*) from general_post_like l join member a on a.id=l.member_id
                   where l.general_post_id=:post and a.deleted_at is null) as likes,
                  exists(select 1 from general_post_like l join member a on a.id=l.member_id
                   where l.general_post_id=:post and a.deleted_at is null and a.id=:viewer) as liked
                from member m where m.id=:author and m.deleted_at is null
                """).param("post", post.id).param("viewer", viewer).param("author", post.memberId)
                .query((rs, row) -> new Artwork(post.id, post.title, post.content, post.memberId,
                        rs.getString("nickname"), rs.getString("profile_image_path"), post.createdAt,
                        post.updatedAt, post.viewCount, rs.getLong("likes"), rs.getBoolean("liked"),
                        rs.getLong("comments"), images)).single();
    }
}
