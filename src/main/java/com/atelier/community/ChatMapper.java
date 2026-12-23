package com.atelier.community;

import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.*;

@Mapper
interface ChatMapper {
    record Room(long id, long lowId, long highId, Long postId) {
        long peer(long me) { return lowId == me ? highId : lowId; }
    }
    record Summary(long id, String peer, String name, String avatar, String postId, String title,
                   String kind, String preview, LocalDateTime sentAt, long unread, long peerRead,
                   boolean selected) {}
    record Message(long id, String sender, String body, LocalDateTime sentAt) {}
    record Listing(long seller, String kind, int price, Integer buyNow, LocalDateTime endsAt,
                   Long buyer, Integer amount, boolean done) {}

    @Select("SELECT id,low_id,high_id,post_id FROM dm_room WHERE id=#{id} AND #{me} IN (low_id,high_id) FOR UPDATE")
    Room lock(long id, long me);

    @Insert("""
        INSERT INTO dm_room(low_id,high_id,post_id,creator,scope_id) VALUES(#{low},#{high},#{post},#{me},COALESCE(#{post},0))
        ON DUPLICATE KEY UPDATE id=id
        """)
    void create(long low, long high, Long post, long me);

    @Select("SELECT id FROM dm_room WHERE low_id=#{low} AND high_id=#{high} AND post_id <=> #{post} FOR UPDATE")
    long find(long low, long high, Long post);

    @Select("""
        SELECT r.id, CAST(m.id AS CHAR) AS peer, m.nickname AS name, m.profile_image_path AS avatar, CAST(r.post_id AS CHAR) AS post_id,
          p.title, IFNULL(l.kind,'direct') AS kind, last_msg.body AS preview, last_msg.sent_at,
          (SELECT COUNT(*) FROM dm_message x WHERE x.room_id=r.id AND x.sender_id=m.id
           AND x.id>IF(r.low_id=#{me},r.low_read,r.high_read)) AS unread,
          IF(r.low_id=#{me},r.high_read,r.low_read) AS peer_read,
          IFNULL(d.buyer_id=IF(p.member_id=#{me},m.id,#{me}),0) AS selected
        FROM dm_room r
        JOIN member m ON m.id=IF(r.low_id=#{me},r.high_id,r.low_id) AND m.deleted_at IS NULL
        LEFT JOIN general_post p ON p.id=r.post_id
        LEFT JOIN market_listing l ON l.post_id=p.id
        LEFT JOIN market_deal d ON d.post_id=p.id
        LEFT JOIN dm_message last_msg ON last_msg.id=(SELECT MAX(x.id) FROM dm_message x WHERE x.room_id=r.id)
        WHERE #{me} IN (r.low_id,r.high_id) AND p.deleted_at IS NULL
        AND (r.creator=#{me} OR last_msg.id IS NOT NULL OR (d.buyer_id=m.id AND l.kind='auction' AND (l.ends_at<=NOW() OR d.amount=l.buy_now)))
        ORDER BY last_msg.id DESC,r.id DESC
        """)
    List<Summary> rooms(long me);

    @Select("""
        SELECT id,CAST(sender_id AS CHAR) AS sender,body,sent_at FROM dm_message
        WHERE room_id=#{id} AND id < #{before} ORDER BY id DESC LIMIT 40
        """)
    List<Message> messages(long id, long before);

    @Insert("INSERT INTO dm_message(room_id,sender_id,body) VALUES(#{id},#{me},#{body})")
    void send(long id, long me, String body);

    @Update("""
        UPDATE dm_room SET low_read=IF(low_id=#{me},GREATEST(low_read,#{through}),low_read),
          high_read=IF(high_id=#{me},GREATEST(high_read,#{through}),high_read)
        WHERE id=#{id} AND EXISTS(SELECT 1 FROM dm_message WHERE room_id=#{id} AND id=#{through})
        """)
    void read(long id, long me, long through);

    @Select("""
        SELECT p.member_id AS seller,l.kind,l.price,l.buy_now,l.ends_at,d.buyer_id AS buyer,d.amount,IFNULL(d.done,0) AS done
        FROM market_listing l JOIN general_post p ON p.id=l.post_id
        LEFT JOIN market_deal d ON d.post_id=l.post_id
        WHERE p.id=#{id} AND p.deleted_at IS NULL FOR UPDATE
        """)
    Listing listing(long id);

    @Insert("""
        INSERT INTO market_deal(post_id,buyer_id,amount,done) VALUES(#{post},#{buyer},#{amount},#{done})
        ON DUPLICATE KEY UPDATE buyer_id=#{buyer},amount=#{amount},done=#{done}
        """)
    void deal(long post, Long buyer, Integer amount, boolean done);

    @Insert("INSERT INTO market_offer(post_id,bidder_id,amount) VALUES(#{post},#{me},#{amount})")
    void bid(long post, long me, int amount);

    record Activity(String postId, int amount, LocalDateTime createdAt, String kind) {}

    @Select("""
        SELECT CAST(o.post_id AS CHAR) AS post_id,o.amount,o.created_at,'입찰' AS kind
        FROM market_offer o JOIN general_post p ON p.id=o.post_id
        WHERE o.bidder_id=#{me} AND p.deleted_at IS NULL
        UNION ALL
        SELECT CAST(d.post_id AS CHAR),d.amount,COALESCE(MAX(x.sent_at),l.ends_at),
          IF(d.done,IF(p.member_id=#{me},'판매 완료','구매 완료'),IF(l.kind='auction','낙찰','예약 중'))
        FROM market_deal d JOIN market_listing l ON l.post_id=d.post_id
        JOIN general_post p ON p.id=d.post_id
        JOIN dm_room r ON r.post_id=d.post_id AND d.buyer_id IN (r.low_id,r.high_id)
        LEFT JOIN dm_message x ON x.room_id=r.id
        WHERE d.buyer_id IS NOT NULL AND #{me} IN (d.buyer_id,p.member_id) AND p.deleted_at IS NULL
          AND (l.kind='sale' OR l.ends_at<=NOW() OR d.amount=l.buy_now)
        GROUP BY d.post_id,d.amount,d.done,p.member_id,l.kind,l.ends_at
        ORDER BY created_at DESC
        """)
    List<Activity> history(long me);

    record Offer(int amount, LocalDateTime createdAt, boolean mine) {}
    @Select("SELECT amount,created_at,IFNULL(bidder_id=#{me},0) AS mine FROM market_offer WHERE post_id=#{post} ORDER BY id DESC")
    List<Offer> offers(long post, Long me);

    @Insert("""
        INSERT INTO market_listing(post_id,kind,price,buy_now,ends_at)
        VALUES(#{post},#{draft.kind},#{draft.price},#{draft.buyNow},#{draft.endsAt})
        """)
    void publish(long post, ChatController.Draft draft);

    @Insert("""
        INSERT INTO market_deal(post_id,dimensions,item_condition,delivery,place)
        VALUES(#{post},#{draft.dimensions},#{draft.condition},#{draft.delivery},#{draft.place})
        """)
    void specs(long post, ChatController.Draft draft);
}
