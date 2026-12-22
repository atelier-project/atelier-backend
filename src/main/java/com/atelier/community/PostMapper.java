package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

@Mapper
interface PostMapper {
    void insert(GeneralPost post);

    void update(GeneralPost post);

    void softDelete(GeneralPost post);

    PostRow findRow(@Param("id") long id, @Param("viewer") Long viewer);

    List<PhotoRow> findPhotos(@Param("ids") Collection<Long> ids);

    long count(@Param("filter") PostSearch.Filter filter, @Param("terms") List<String> terms);

    List<PostRow> search(@Param("filter") PostSearch.Filter filter, @Param("terms") List<String> terms,
                         @Param("viewer") Long viewer, @Param("limit") int limit, @Param("offset") long offset);

    List<PostRow> gallery(@Param("gallery") String gallery, @Param("key") Object key, @Param("viewer") Long viewer,
                          @Param("limit") int limit, @Param("offset") long offset);
}
