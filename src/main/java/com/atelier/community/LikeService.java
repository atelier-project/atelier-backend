package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
class LikeService {
    private final LikeMapper mapper;
    private final CommunityAccess access;
    private final CommentService comments;

    void setPostLike(Long authenticatedId, long postId, boolean liked) {
        var actor = access.activeMember(authenticatedId);
        access.visiblePost(postId);
        if (liked) {
            mapper.insertPostLike(actor.id(), postId, PostService.now());
        } else {
            mapper.deletePostLike(actor.id(), postId);
        }
    }

    void setCommentLike(Long authenticatedId, long postId, long commentId, boolean liked) {
        var actor = access.activeMember(authenticatedId);
        comments.owner(postId, commentId);
        if (liked) {
            mapper.insertCommentLike(actor.id(), commentId, PostService.now());
        } else {
            mapper.deleteCommentLike(actor.id(), commentId);
        }
    }
}
