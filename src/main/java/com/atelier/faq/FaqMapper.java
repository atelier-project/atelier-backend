package com.atelier.faq;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface FaqMapper {

    void insert(Faq faq);

    /** 작성 순서대로 전체. */
    List<Faq> selectAll();

    int countAlive(@Param("id") long id);

    void update(@Param("id") long id, @Param("title") String title, @Param("content") String content);

    void softDelete(@Param("id") long id);
}
