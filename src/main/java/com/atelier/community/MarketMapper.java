package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
interface MarketMapper {
    record Listing(long postId, String kind, int price, Integer buyNow, LocalDateTime endsAt, Integer amount, boolean done, String dimensions, String itemCondition, String delivery, String place) {}

    @Select("""
            SELECT l.post_id,l.kind,l.price,l.buy_now,l.ends_at,d.amount,IFNULL(d.done,0) AS done,d.dimensions,d.item_condition,d.delivery,d.place FROM market_listing l
            LEFT JOIN market_deal d ON d.post_id=l.post_id
            JOIN general_post p ON p.id = l.post_id
            JOIN member m ON m.id = p.member_id
            WHERE p.deleted_at IS NULL AND m.deleted_at IS NULL
            ORDER BY p.created_at DESC, p.id DESC
            """)
    List<Listing> findVisible();
}
