package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDate;
import java.util.List;

@Mapper
interface ExhibitionMapper {
    List<ExhibitionController.Exhibition> findAll(@Param("on") LocalDate on);

    ExhibitionController.Exhibition find(@Param("id") String id);
}
