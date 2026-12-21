package com.atelier.community;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.*;

@Component
@RequiredArgsConstructor
class CommunityAccess {
    private final EntityManager em;

    record Actor(long id, boolean admin) {
        void requireOwner(long owner, boolean deleting) {
            if (id != owner && !(deleting && admin)) throw new ResponseStatusException(FORBIDDEN);
        }
    }

    Actor activeMember(Long authenticatedId) {
        if (authenticatedId == null) throw new ResponseStatusException(UNAUTHORIZED);
        var role = em.createNativeQuery("select role from member where id=?1 and deleted_at is null", String.class)
                .setParameter(1, authenticatedId).getSingleResultOrNull();
        if (role == null) throw new ResponseStatusException(UNAUTHORIZED);
        return new Actor(authenticatedId, "ADMIN".equals(role));
    }

    GeneralPost visiblePost(long id) {
        return findPost(id, false);
    }

    GeneralPost lockVisiblePost(long id) {
        return findPost(id, true);
    }

    private GeneralPost findPost(long id, boolean lock) {
        var post = em.createNativeQuery("""
                select p.* from general_post p join member m on m.id=p.member_id
                where p.id=?1 and p.deleted_at is null and m.deleted_at is null
                """ + (lock ? " for update of p" : ""), GeneralPost.class).setParameter(1, id).getSingleResultOrNull();
        if (post == null) throw new ResponseStatusException(NOT_FOUND);
        return (GeneralPost) post;
    }
}
