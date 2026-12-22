package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface ViewMapper {
    int countPost(@Param("id") long id);

    int countNotice(@Param("id") long id);
}
