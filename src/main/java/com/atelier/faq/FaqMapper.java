package com.atelier.faq;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface FaqMapper {
    List<FaqController.Answer> findActive();

    void insert(NewFaq faq);

    int update(@Param("id") long id, @Param("title") String title, @Param("content") String content,
               @Param("now") LocalDateTime now);

    int softDelete(@Param("id") long id, @Param("now") LocalDateTime now);
}
