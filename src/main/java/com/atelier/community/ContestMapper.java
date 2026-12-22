package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface ContestMapper {
    List<ContestController.Contest> findActive(@Param("now") LocalDateTime now);

    ContestController.Contest find(@Param("id") String id);

    Long lockPostOwner(@Param("postId") long postId);

    long countPhotos(@Param("postId") long postId);

    void insertEntry(@Param("contestId") String contestId, @Param("postId") long postId,
                     @Param("now") LocalDateTime now);
}
