package com.atelier.post;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PostMapper {

    void insert(PostRow post);

    /** 삭제되지 않은 게시물(작성자도 탈퇴하지 않은 경우)의 상세. */
    PostRow findDetail(@Param("id") long id, @Param("viewerId") Long viewerId);

    List<PostRow> selectList(@Param("cursor") Long cursor, @Param("limit") int limit,
                             @Param("viewerId") Long viewerId);

    List<PostRow> selectByMember(@Param("memberId") long memberId, @Param("cursor") Long cursor,
                                 @Param("limit") int limit, @Param("viewerId") Long viewerId);

    /** 좋아요한 날짜 최신순. cursorId는 좋아요 id. */
    List<PostRow> selectLikedBy(@Param("memberId") long memberId, @Param("cursor") Long cursor,
                                @Param("limit") int limit);

    int countAlive(@Param("id") long id);

    void update(@Param("id") long id, @Param("title") String title, @Param("content") String content);

    void softDelete(@Param("id") long id);

    void increaseViewCount(@Param("id") long id);

    void insertLike(@Param("postId") long postId, @Param("memberId") long memberId);

    void deleteLike(@Param("postId") long postId, @Param("memberId") long memberId);
}
