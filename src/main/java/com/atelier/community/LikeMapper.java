package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
interface LikeMapper {
    void insertPostLike(@Param("memberId") long memberId, @Param("postId") long postId,
                        @Param("now") LocalDateTime now);

    void deletePostLike(@Param("memberId") long memberId, @Param("postId") long postId);

    void insertCommentLike(@Param("memberId") long memberId, @Param("commentId") long commentId,
                           @Param("now") LocalDateTime now);

    void deleteCommentLike(@Param("memberId") long memberId, @Param("commentId") long commentId);
}
