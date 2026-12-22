package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
interface AccessMapper {
    String findActiveRole(@Param("id") long id);

    Long findActiveMemberIdByNickname(@Param("nickname") String nickname);

    GeneralPost findVisiblePost(@Param("id") long id, @Param("lock") boolean lock);
}
