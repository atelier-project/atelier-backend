package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface UploadMapper {
    void insert(NewUpload upload);

    List<UploadStore.Stored> findLinkedForUpdate(@Param("type") String type, @Param("target") long target);

    int link(@Param("target") long target, @Param("sortOrder") int sortOrder, @Param("now") LocalDateTime now,
             @Param("id") long id, @Param("type") String type, @Param("member") long member);

    List<UploadStore.Stored> findByTargetsForUpdate(@Param("types") List<String> types, @Param("ids") List<Long> ids);

    List<UploadStore.Stored> findUnusedForUpdate(@Param("cutoff") LocalDateTime cutoff);

    void delete(@Param("id") long id);

    UploadStore.Download findDownload(@Param("target") long target, @Param("fileId") long fileId,
                                      @Param("notice") boolean notice);

    UploadStore.Download findMarketDownload(@Param("target") long target, @Param("fileId") long fileId);
}
