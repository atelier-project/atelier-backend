package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
interface HomeMapper {
    List<ArtistWorkRow> findFeaturedArtistWorks();
}
