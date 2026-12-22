package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface MarketMapper {
    record Listing(long postId, String kind, int price, Integer buyNow, LocalDateTime endsAt) {}

    @Select("""
            SELECT l.* FROM market_listing l
            JOIN general_post p ON p.id = l.post_id
            JOIN member m ON m.id = p.member_id
            WHERE p.deleted_at IS NULL AND m.deleted_at IS NULL
            ORDER BY p.created_at DESC, p.id DESC
            """)
    List<Listing> findVisible();
}
