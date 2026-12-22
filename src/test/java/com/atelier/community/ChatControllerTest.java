package com.atelier.community;

import java.security.Principal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class ChatControllerTest {
    @Autowired ChatController chat;
    @Autowired JdbcTemplate sql;
    @Autowired PostService posts;
    final Principal seller = () -> "-801";
    final Principal buyer = () -> "-802";
    final Principal other = () -> "-803";

    @BeforeEach
    void setup() {
        for (long id : List.of(-801L, -802L, -803L)) {
            String name = "dm-test" + id;
            sql.update("""
                INSERT INTO member(id,nickname,email,phone,password,name,birth_date,created_at,updated_at)
                VALUES(?,?,?,?,'unused','test','2000-01-01',NOW(),NOW())
                """, id, name, name + "@example.invalid", name);
        }
    }

    @Test
    void directRoomIsPrivateAndReadCursorIsMonotonic() {
        long id = chat.open(buyer, new ChatController.Target(-801, null));
        assertThat(chat.open(seller, new ChatController.Target(-802, null))).isEqualTo(id);
        chat.send(buyer, id, new ChatController.Text("hello"));
        chat.send(buyer, id, new ChatController.Text("world"));
        var rows = chat.messages(seller, id, Long.MAX_VALUE);
        assertThat(rows).extracting(ChatMapper.Message::body).containsExactly("hello", "world");
        assertThat(chat.rooms(seller).getFirst().unread()).isEqualTo(2);
        chat.read(seller, id, rows.getLast().id());
        chat.read(seller, id, rows.getFirst().id());
        assertThat(chat.rooms(seller).getFirst().unread()).isZero();
        assertThatThrownBy(() -> chat.messages(other, id, Long.MAX_VALUE)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void sellerCanOnlyCompleteWithReservedBuyer() {
        long post = posts.save(-801L, null, "sale", "description", List.of());
        sql.update("INSERT INTO market_listing(post_id,kind,price) VALUES(?,'sale',1000)", post);
        long first = chat.open(buyer, new ChatController.Target(-801, post));
        long second = chat.open(other, new ChatController.Target(-801, post));
        chat.deal(seller, first, "reserve");
        assertThatThrownBy(() -> chat.deal(seller, second, "complete")).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> chat.deal(buyer, first, "complete")).isInstanceOf(ResponseStatusException.class);
        chat.deal(seller, first, "complete");
        assertThatThrownBy(() -> chat.deal(seller, first, "cancel")).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void onlyWinningBidCanCompleteAfterDeadline() {
        long post = posts.save(-801L, null, "auction", "description", List.of());
        sql.update("INSERT INTO market_listing(post_id,kind,price,ends_at) VALUES(?,'auction',1000,?)",
                post, PostService.now().plusDays(1));
        long first = chat.bid(buyer, post, 2000);
        long winner = chat.bid(other, post, 3000);
        assertThatThrownBy(() -> chat.deal(seller, winner, "complete")).isInstanceOf(ResponseStatusException.class);
        sql.update("UPDATE market_listing SET ends_at=? WHERE post_id=?", PostService.now().minusSeconds(1), post);
        assertThatThrownBy(() -> chat.deal(seller, first, "complete")).isInstanceOf(ResponseStatusException.class);
        chat.deal(seller, winner, "complete");
        assertThat(chat.history(other)).extracting(ChatMapper.Activity::kind).contains("입찰", "구매 완료");
    }
}
