package com.atelier.file;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UploadFileMapper {

    void insert(UploadFile file);

    UploadFile findById(@Param("id") long id);

    List<UploadFile> findByTarget(@Param("targetType") String targetType, @Param("targetId") long targetId);

    void updateSortOrder(@Param("id") long id, @Param("sortOrder") int sortOrder);

    void deleteById(@Param("id") long id);

    /** 웹 에디터에 올렸지만 아직 공지에 연결되지 않은 사진을 공지에 연결한다. */
    int attachEditorImages(@Param("noticeId") long noticeId, @Param("memberId") long memberId,
                           @Param("ids") List<Long> ids);

    /** 파일이 속한 글이 삭제되지 않았는지(접근 가능한지) 확인한다. */
    boolean isAccessible(@Param("id") long id);
}
