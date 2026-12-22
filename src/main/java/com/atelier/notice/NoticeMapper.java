package com.atelier.notice;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface NoticeMapper {
    record Summary(long id, String title, LocalDateTime createdAt, int views, Integer pinOrder,
                   String authorName, long attachmentCount) {}

    /** id는 항상 값이 있어야 이웃 글이 없어도 행이 객체로 만들어진다. */
    record Neighbors(long id, Long previousId, String previousTitle, Long nextId, String nextTitle) {}

    record Upload(long id, String name, String type) {}

    long countMatches(@Param("keyword") String keyword, @Param("start") LocalDateTime start,
                      @Param("end") LocalDateTime end);

    List<Summary> search(@Param("keyword") String keyword, @Param("start") LocalDateTime start,
                         @Param("end") LocalDateTime end, @Param("size") int size, @Param("offset") long offset);

    Notice find(@Param("id") long id);

    Neighbors neighbors(@Param("id") long id);

    List<Upload> uploads(@Param("id") long id);

    void insert(NewNotice notice);

    int update(@Param("id") long id, @Param("title") String title, @Param("content") String content,
               @Param("now") LocalDateTime now);

    int softDelete(@Param("id") long id, @Param("now") LocalDateTime now);

    void clearPins();

    int pin(@Param("id") long id, @Param("order") int order);
}
