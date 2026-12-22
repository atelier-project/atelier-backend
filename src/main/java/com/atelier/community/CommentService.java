package com.atelier.community;

import lombok.RequiredArgsConstructor;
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
    private final CommentMapper mapper;
    private final CommunityAccess access;

    record Reply(long id, long authorId, String nickname, String profileImagePath, String content,
                 LocalDateTime createdAt, LocalDateTime updatedAt, long likes, boolean liked) {}
    record Mine(long id, String content, LocalDateTime createdAt, long postId, String postTitle) {}

    @Transactional(readOnly = true)
    List<Reply> list(long postId, Long viewer, int page, boolean popular) {
        if (page < 0 || page > Integer.MAX_VALUE / 20) throw new ResponseStatusException(BAD_REQUEST);
        access.visiblePost(postId);
        return mapper.findByPost(postId, viewer, popular, page * 20);
    }

    @Transactional(readOnly = true)
    List<Mine> mine(long memberId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(BAD_REQUEST);
        return mapper.findByMember(memberId, (long) page * size, size);
    }

    long owner(long postId, long commentId) {
        access.visiblePost(postId);
        Long owner = mapper.findOwner(postId, commentId);
        if (owner == null) throw new ResponseStatusException(NOT_FOUND);
        return owner;
    }

    long save(Long authenticatedId, long postId, Long commentId, String content) {
        var actor = access.activeMember(authenticatedId);
        if (content == null || content.isBlank() || content.length() > 1000) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        var now = PostService.now();
        if (commentId == null) {
            access.visiblePost(postId);
            var comment = new NewComment(postId, actor.id(), content.strip(), now);
            mapper.insert(comment);
            return comment.id;
        }
        actor.requireOwner(owner(postId, commentId), false);
        mapper.update(commentId, content.strip(), now);
        return commentId;
    }

    void delete(Long authenticatedId, long postId, long commentId) {
        var actor = access.activeMember(authenticatedId);
        actor.requireOwner(owner(postId, commentId), true);
        mapper.softDelete(commentId, PostService.now());
    }
}
