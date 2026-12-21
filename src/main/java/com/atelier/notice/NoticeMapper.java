package com.atelier.notice;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NoticeMapper {

    void insert(NoticeRow notice);

    NoticeRow findAlive(@Param("id") long id);

    void update(@Param("id") long id, @Param("title") String title, @Param("content") String content);

    /** 소프트 삭제(고정 공지면 고정도 해제). */
    void softDelete(@Param("id") long id);

    void increaseViewCount(@Param("id") long id);

    /** 고정 공지(고정 순서) → 일반 공지(최신순). */
    List<NoticeRow> selectList(@Param("offset") int offset, @Param("limit") int limit);

    long countAlive();

    /** 목록 순서대로 삭제되지 않은 공지 id 전체. */
    List<Long> selectOrderedIds();

    void clearPins();

    void setPin(@Param("id") long id, @Param("pinOrder") int pinOrder);

    int countAliveByIds(@Param("ids") List<Long> ids);
}
