package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface CommentMapper {
    List<CommentService.Reply> findByPost(@Param("postId") long postId, @Param("viewer") Long viewer,
                                          @Param("popular") boolean popular, @Param("offset") int offset);

    List<CommentService.Mine> findByMember(@Param("memberId") long memberId, @Param("offset") long offset,
                                           @Param("limit") int limit);

    Long findOwner(@Param("postId") long postId, @Param("commentId") long commentId);

    void insert(NewComment comment);

    void update(@Param("id") long id, @Param("content") String content, @Param("now") LocalDateTime now);

    void softDelete(@Param("id") long id, @Param("now") LocalDateTime now);
}
