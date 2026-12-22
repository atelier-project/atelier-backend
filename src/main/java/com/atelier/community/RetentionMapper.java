package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface RetentionMapper {
    // table은 ContentRetention.Target 상수만 전달한다.
    List<Long> lockExpired(@Param("table") String table, @Param("cutoff") LocalDateTime cutoff,
                           @Param("limit") int limit);

    int delete(@Param("table") String table, @Param("ids") List<Long> ids, @Param("cutoff") LocalDateTime cutoff);
}
