package com.atelier.comment;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CommentMapper {

    void insert(CommentRow comment);

    /** 댓글 · 댓글 작성자 · 게시물 · 게시물 작성자가 모두 삭제되지 않은 경우만 조회. */
    CommentRow findAlive(@Param("id") long id);

    List<CommentRow> selectByPost(@Param("postId") long postId, @Param("popular") boolean popular,
                                  @Param("offset") int offset, @Param("limit") int limit,
                                  @Param("viewerId") Long viewerId);

    List<CommentRow> selectByMember(@Param("memberId") long memberId, @Param("cursor") Long cursor,
                                    @Param("limit") int limit);

    void update(@Param("id") long id, @Param("content") String content);

    void softDelete(@Param("id") long id);

    void insertLike(@Param("commentId") long commentId, @Param("memberId") long memberId);

    void deleteLike(@Param("commentId") long commentId, @Param("memberId") long memberId);
}
