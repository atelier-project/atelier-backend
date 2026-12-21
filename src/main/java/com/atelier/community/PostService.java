package com.atelier.community;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
@Transactional
class PostService {
    private final EntityManager em;
    private final CommunityAccess access;

    static LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Seoul")).withNano(0);
    }

    long save(Long authenticatedId, Long postId, String title, String description, List<Long> imageIds) {
        var actor = access.activeMember(authenticatedId);
        if (title == null || title.isBlank() || title.length() > 100
                || (description != null && description.length() > 2000)
                || (imageIds.isEmpty() && (description == null || description.isBlank()))
                || imageIds.size() > 10 || imageIds.stream().distinct().count() != imageIds.size()) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        var post = postId == null ? new GeneralPost() : access.visiblePost(postId);
        if (postId == null) {
            post.memberId = actor.id();
            post.createdAt = now();
        } else {
            actor.requireOwner(post.memberId, false);
        }
        post.title = title.strip();
        post.content = description == null ? null : description.strip();
        post.updatedAt = now();
        if (postId == null) em.persist(post);

        for (int i = 0; i < imageIds.size(); i++) {
            int count = em.createNativeQuery("""
                    update upload_file set target_id=?1, sort_order=?2, updated_at=?3
                    where id=?4 and member_id=?5 and target_type='GENERAL_POST_IMAGE'
                      and (target_id is null or target_id=?1)
                    """).setParameter(1, post.id).setParameter(2, i).setParameter(3, now())
                    .setParameter(4, imageIds.get(i)).setParameter(5, actor.id()).executeUpdate();
            if (count != 1) throw new ResponseStatusException(BAD_REQUEST);
        }
        if (postId != null) {
            var old = em.createNativeQuery("""
                    select id from upload_file where target_type='GENERAL_POST_IMAGE' and target_id=?1
                    """, Long.class).setParameter(1, post.id).getResultList();
            for (Object fileId : old) {
                if (!imageIds.contains(fileId)) {
                    em.createNativeQuery("delete from upload_file where id=?1 and target_id=?2")
                            .setParameter(1, fileId).setParameter(2, post.id).executeUpdate();
                }
            }
        }
        return post.id;
    }

    void delete(Long authenticatedId, long id) {
        var actor = access.activeMember(authenticatedId);
        var post = access.visiblePost(id);
        actor.requireOwner(post.memberId, true);
        post.deletedAt = now();
    }

    @Transactional(readOnly = true)
    List<GeneralPost> list(String keyword, int page, boolean popular) {
        if (page < 0 || page > Integer.MAX_VALUE / 24) throw new ResponseStatusException(BAD_REQUEST);
        String order = popular ? """
                (select count(*) from general_post_like l join member a on a.id=l.member_id
                 where l.general_post_id=p.id and a.deleted_at is null) desc,
                """ : "";
        return em.unwrap(org.hibernate.Session.class).createNativeQuery("""
                select p.* from general_post p join member m on m.id=p.member_id
                where p.deleted_at is null and m.deleted_at is null
                  and (locate(?1,p.title)>0 or locate(?1,p.content)>0 or locate(?1,m.nickname)>0)
                order by
                """ + order + " p.created_at desc, p.id desc", GeneralPost.class)
                .setParameter(1, keyword).setFirstResult(page * 24).setMaxResults(24).getResultList();
    }
}
