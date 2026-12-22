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
    private final UploadStore uploads;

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
        var post = postId == null ? new GeneralPost() : access.lockVisiblePost(postId);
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

        em.flush();
        uploads.link(actor.id(), UploadStore.Kind.GENERAL_POST_IMAGE, post.id, imageIds);
        return post.id;
    }

    void delete(Long authenticatedId, long id) {
        var actor = access.activeMember(authenticatedId);
        var post = access.lockVisiblePost(id);
        actor.requireOwner(post.memberId, true);
        post.deletedAt = now();
        em.flush();
    }
}
