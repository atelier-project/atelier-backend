package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface StudioMapper {
    List<StudioController.Studio> search(@Param("viewer") Long viewer, @Param("keyword") String keyword,
                                         @Param("region") String region, @Param("joinedOnly") boolean joinedOnly);

    StudioController.Studio find(@Param("id") String id, @Param("viewer") Long viewer);

    List<String> findRegions();

    void join(@Param("studioId") String studioId, @Param("memberId") long memberId, @Param("now") LocalDateTime now);

    void leave(@Param("studioId") String studioId, @Param("memberId") long memberId);

    Long lockMembership(@Param("studioId") String studioId, @Param("memberId") long memberId);

    List<StudioController.Message> messagesAfter(@Param("studioId") String studioId, @Param("after") long after);

    List<StudioController.Message> messagesBefore(@Param("studioId") String studioId, @Param("before") long before);

    void insertMessage(NewStudioMessage message);
}
