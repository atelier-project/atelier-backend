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
    @Autowired PostSearch search;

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
        assertThat(search.search(new PostSearch.Filter("revised", "likes", 0, false), 0, 24, null)
                .content()).extracting(PostReader.Artwork::id).contains(id);
        assertThat(reader.detail(id, null).title()).isEqualTo("revised");
        posts.delete(-12L, id);
        assertThat(search.search(new PostSearch.Filter("revised", "latest", 0, false), 0, 24, null)
                .content()).extracting(PostReader.Artwork::id).doesNotContain(id);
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

    @Autowired CommentService comments;

    @Test
    void editsAndRemovesComments() {
        long post = posts.save(-10L, null, "test", "story", List.of());
        long id = comments.save(-11L, post, null, "hello");
        comments.save(-11L, post, id, "edited");
        assertThat(comments.list(post, null, 0, true)).extracting(CommentService.Reply::content)
                .containsExactly("edited");
        comments.delete(-12L, post, id);
        assertThat(comments.list(post, -11L, 0, false)).isEmpty();
    }

    @Test
    void rejectsAnonymousComments() {
        assertThatThrownBy(() -> comments.save(null, 1L, null, "hello"))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("401");
    }

    @Autowired LikeService likes;

    @Test
    void repeatedLikesCountOnceAndChangeRanking() {
        long post = posts.save(-10L, null, "test", "story", List.of());
        long first = comments.save(-11L, post, null, "first");
        comments.save(-11L, post, null, "second");
        for (int i = 0; i < 2; i++) {
            likes.setPostLike(-11L, post, true);
            likes.setCommentLike(-10L, post, first, true);
        }
        assertThat(reader.detail(post, -11L).likes()).isOne();
        assertThat(reader.detail(post, -11L).liked()).isTrue();
        var top = comments.list(post, -10L, 0, true).getFirst();
        assertThat(top.id()).isEqualTo(first);
        assertThat(top.likes()).isOne();
        assertThat(top.liked()).isTrue();
        likes.setPostLike(-11L, post, false);
        likes.setCommentLike(-10L, post, first, false);
        assertThat(reader.detail(post, -11L).likes()).isZero();
        assertThat(comments.list(post, -10L, 0, true).getFirst().content()).isEqualTo("second");
    }

    @Test
    void deletedCommentsCannotReceiveLikes() {
        long post = posts.save(-10L, null, "test", "story", List.of());
        long id = comments.save(-11L, post, null, "first");
        comments.delete(-11L, post, id);
        assertThatThrownBy(() -> likes.setCommentLike(-10L, post, id, true))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("404");
    }
}
