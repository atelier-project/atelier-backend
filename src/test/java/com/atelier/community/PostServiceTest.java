package com.atelier.community;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class PostServiceTest {
    @Autowired JdbcTemplate db;
    @Autowired PostService posts;
    @Autowired PostReader reader;

    @BeforeEach
    void members() {
        for (long id : List.of(-10L, -11L, -12L)) {
            String name = "community-test" + id;
            db.update("""
                insert into member(id,nickname,email,phone,password,name,birth_date,role,created_at,updated_at)
                values(?,?,?,?,'unused','test','2000-01-01',?,now(),now())
                """, id, name, name + "@example.invalid", name, id == -12 ? "ADMIN" : "USER");
        }
    }

    @Test
    void editsTextPostAndHidesDeletedPosts() {
        long id = posts.save(-10L, null, "test", "story", List.of());
        posts.save(-10L, id, "revised", "story", List.of());
        assertThat(posts.list("revised", 0, true)).extracting(p -> p.id).contains(id);
        assertThat(reader.detail(id, null).title()).isEqualTo("revised");
        posts.delete(-12L, id);
        assertThat(posts.list("revised", 0, false)).extracting(p -> p.id).doesNotContain(id);
    }

    @Test
    void rejectsForeignEdits() {
        long id = posts.save(-10L, null, "test", "story", List.of());
        assertThatThrownBy(() -> posts.save(-11L, id, "other", "story", List.of()))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("403");
    }

    @Test
    void requiresTextOrPhotos() {
        assertThatThrownBy(() -> posts.save(-10L, null, "test", " ", List.of()))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("400");
    }
}
