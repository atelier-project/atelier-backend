package com.atelier.community;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.security.Principal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class CommunityApiTest {
    @Autowired JdbcTemplate db;
    @Autowired jakarta.persistence.EntityManager em;
    @Autowired WebApplicationContext context;
    MockMvc mvc;
    final Principal user = () -> "-301";
    final Principal admin = () -> "-302";

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        db.update("""
            insert into member(id,nickname,email,phone,password,name,birth_date,role,created_at,updated_at) values
            (-301,'api-user','api@example.invalid','api-user','unused','test','2000-01-01','USER',now(),now()),
            (-302,'api-admin','admin@example.invalid','api-admin','unused','test','2000-01-01','ADMIN',now(),now())
            """);
    }

    long key() {
        return db.queryForObject("select last_insert_id()", Long.class);
    }

    @Test
    void postCommentAndLikes() throws Exception {
        String draft = "{\"title\":\"art\",\"description\":\"story\"}";
        mvc.perform(post("/posts").contentType("application/json").content(draft))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/posts").principal(user).contentType("application/json").content(draft))
                .andExpect(status().isCreated());
        String path = "/posts/" + key();
        var session = new MockHttpSession();
        for (int i = 0; i < 2; i++) {
            em.flush();
            em.clear();
            mvc.perform(get(path).session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.views").value(1));
        }
        mvc.perform(put(path).principal(admin).contentType("application/json").content(draft))
                .andExpect(status().isForbidden());
        mvc.perform(put(path + "/like").principal(user)).andExpect(status().isNoContent());
        mvc.perform(post(path + "/comments").principal(user).contentType("application/json")
                .content("{\"content\":\"hello\"}")).andExpect(status().isCreated());
        String reply = path + "/comments/" + key();
        mvc.perform(get(path + "/comments").param("format","screen"))
                .andExpect(jsonPath("$[0].text").value("hello")).andExpect(jsonPath("$[0].authorId").isString());
        mvc.perform(put(reply + "/like").principal(admin)).andExpect(status().isNoContent());
        mvc.perform(get(path + "/comments").principal(admin)).andExpect(jsonPath("$[0].liked").value(true));
        mvc.perform(delete(reply + "/like").principal(admin)).andExpect(status().isNoContent());
        mvc.perform(put(reply).principal(user).contentType("application/json").content("{\"content\":\"new\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/posts").param("keyword","art").principal(user)).andExpect(status().isOk());
        mvc.perform(delete(reply).principal(admin)).andExpect(status().isNoContent());
        mvc.perform(delete(path + "/like").principal(user)).andExpect(status().isNoContent());
        mvc.perform(delete(path).principal(admin)).andExpect(status().isNoContent());
        em.flush();
        em.clear();
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void readsHomeExhibitionsAndStudioLists() throws Exception {
        db.update("insert into exhibition values('ex-test','kind','t','d','c','2000-01-01','2999-12-31')");
        db.update("insert into studio values('st-test','studio-test','region-test','d','i','m')");
        mvc.perform(get("/exhibitions").param("activeOnly","true")).andExpect(status().isOk());
        mvc.perform(get("/exhibitions/ex-test")).andExpect(jsonPath("$.period").value("2000.01.01 – 2999.12.31"));
        mvc.perform(get("/studios").param("region","region-test")).andExpect(jsonPath("$[0].id").value("st-test"));
        mvc.perform(get("/studios/regions")).andExpect(status().isOk());
        mvc.perform(get("/home/feed")).andExpect(status().isOk());
        mvc.perform(get("/home/highlights")).andExpect(status().isOk());
        mvc.perform(get("/home/artists")).andExpect(status().isOk());
        mvc.perform(get("/contests")).andExpect(status().isOk());
    }
    @Test
    void listsMyComments() throws Exception {
        db.update("insert into general_post(id,member_id,title,created_at,updated_at) values(-802,-301,'mine',now(),now())");
        db.update("insert into comment(general_post_id,member_id,content,created_at,updated_at) values(-802,-302,'hi',now(),now())");
        mvc.perform(get("/members/me/comments").principal(admin))
                .andExpect(jsonPath("$[0].content").value("hi")).andExpect(jsonPath("$[0].postId").value("-802"))
                .andExpect(jsonPath("$[0].postTitle").value("mine"));
    }
    @Test
    void listsMemberAndLikedPosts() throws Exception {
        db.update("insert into general_post(id,member_id,title,created_at,updated_at) values(-801,-301,'mine',now(),now())");
        db.update("insert into general_post_like(member_id,general_post_id,created_at,updated_at) values(-302,-801,now(),now())");
        mvc.perform(get("/members/api-user/posts")).andExpect(jsonPath("$[0].id").value("-801"));
        mvc.perform(get("/members/me/liked-posts").principal(admin)).andExpect(jsonPath("$[0].id").value("-801"));
        mvc.perform(get("/members/me/liked-posts")).andExpect(status().isUnauthorized());
    }
    @Test
    void uploadAndReadPhotoOnlyPost() throws Exception {
        byte[] png = java.util.Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRfoAAAAASUVORK5CYII=");
        var file = new org.springframework.mock.web.MockMultipartFile("file", "art.png", "image/png", png);
        mvc.perform(multipart("/posts/images").file(file).principal(user)).andExpect(status().isCreated());
        long imageId = key();
        String json = "{\"title\":\"photo\",\"imageIds\":[" + imageId + "]}";
        mvc.perform(post("/posts").principal(admin).contentType("application/json").content(json))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/posts").principal(user).contentType("application/json").content(json))
                .andExpect(status().isCreated());
        String post = "/posts/" + key();
        String image = post + "/images/" + imageId;
        mvc.perform(get(post)).andExpect(jsonPath("$.images[0].url").value(image));
        mvc.perform(get(post).param("format","screen")).andExpect(jsonPath("$.type").value("community"))
                .andExpect(jsonPath("$.author.name").value("api-user"))
                .andExpect(jsonPath("$.images[0]").isString()).andExpect(jsonPath("$.updatedAt").doesNotExist())
                .andExpect(jsonPath("$.imageIds[0]").value(Long.toString(imageId)));
        mvc.perform(get(image)).andExpect(status().isOk()).andExpect(content().bytes(png));
        mvc.perform(put(post).principal(user).contentType("application/json")
                .content("{\"title\":\"new\",\"description\":\"story\"}")).andExpect(status().isOk());
        mvc.perform(get(image)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsDisguisedImage() throws Exception {
        var file = new org.springframework.mock.web.MockMultipartFile("file", "bad.png", "image/png", new byte[]{1});
        mvc.perform(multipart("/posts/images").file(file).principal(user)).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void managesPinnedNoticeAndProtectsDeletedFiles() throws Exception {
        var file = new org.springframework.mock.web.MockMultipartFile("file", "안내.pdf", "application/pdf",
                "%PDF-1.4".getBytes());
        mvc.perform(multipart("/notices/files").file(file).principal(admin)).andExpect(status().isCreated());
        long fileId = key();
        String draft = "{\"title\":\"news\",\"content\":\"story\",\"fileIds\":[" + fileId + "]}";
        mvc.perform(post("/notices").principal(user).contentType("application/json").content(draft))
                .andExpect(status().isForbidden());
        mvc.perform(post("/notices").principal(admin).contentType("application/json").content(draft))
                .andExpect(status().isCreated());
        long id = key();
        String path = "/notices/" + id;
        mvc.perform(put(path).principal(admin).contentType("application/json").content(draft))
                .andExpect(status().isOk());
        mvc.perform(put("/notices/pins").principal(admin).contentType("application/json").content("[" + id + "]"))
                .andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(jsonPath("$.pinOrder").value(1)).andExpect(jsonPath("$.views").value(1));
        String download = path + "/files/" + fileId;
        mvc.perform(get(download)).andExpect(status().isOk()).andExpect(content().bytes(file.getBytes()));
        mvc.perform(delete(path).principal(admin)).andExpect(status().isNoContent());
        mvc.perform(get(download)).andExpect(status().isNotFound());
    }

    @Test
    void managesFaqAsAdmin() throws Exception {
        String draft = "{\"title\":\"question\",\"content\":\"answer\"}";
        mvc.perform(post("/faqs").principal(user).contentType("application/json").content(draft))
                .andExpect(status().isForbidden());
        mvc.perform(post("/faqs").principal(admin).contentType("application/json").content(draft))
                .andExpect(status().isCreated());
        String path = "/faqs/" + key();
        mvc.perform(put(path).principal(admin).contentType("application/json").content(draft.replace("answer", "new")))
                .andExpect(status().isOk());
        mvc.perform(get("/faqs")).andExpect(status().isOk());
        mvc.perform(delete(path).principal(admin)).andExpect(status().isNoContent());
        mvc.perform(put(path).principal(admin).contentType("application/json").content(draft))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchesAcrossFieldsBeforeCountingAndPaging() throws Exception {
        db.update("""
            insert into general_post(id,member_id,title,content,view_count,created_at,updated_at) values
            (-401,-301,'winter-atelier','blue',5,now(),now()),
            (-402,-301,'winter-atelier','blue',15,now(),now()),
            (-403,-301,'winter-atelier','red',30,now(),now())
            """);
        db.update("""
            insert into general_post_like(member_id,general_post_id,created_at,updated_at)
            values(-302,-401,now(),now())
            """);
        for (int i = 0; i < 2; i++) {
            db.update("""
                insert into upload_file(member_id,target_type,target_id,original_name,stored_path,
                    content_type,file_size,sort_order,created_at,updated_at)
                values(-301,'GENERAL_POST_IMAGE',-401,'test.png',?,'image/png',10,?,now(),now())
                """, "search-test-" + i, i);
        }
        String query = "winter-atelier  blue api-user";
        mvc.perform(get("/posts").param("keyword", query).param("sort","views").param("size","1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2)).andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.content[0].id").value(-402));
        mvc.perform(get("/posts").param("keyword", query).param("sort","likes").param("size","1")
                        .param("page","1"))
                .andExpect(jsonPath("$.hasNext").value(false)).andExpect(jsonPath("$.content[0].id").value(-402));
        mvc.perform(get("/posts").param("keyword", query).param("multiplePhotos","true")
                        .param("popularOnly","true").param("paged","true").principal(admin))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].liked").value(true))
                .andExpect(jsonPath("$.content[0].images.length()").value(2));
        mvc.perform(get("/posts").param("keyword", query).param("size","1").param("page","10"))
                .andExpect(jsonPath("$.content").isEmpty()).andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/home/feed")).andExpect(jsonPath("$.size").value(4));
        mvc.perform(get("/home/artists")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].previewWorks[0].image").isString());
        mvc.perform(get("/home/highlights")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].images").isArray());
        mvc.perform(get("/posts").param("size","0")).andExpect(status().isBadRequest());
    }

    void galleryPost() {
        db.update("""
                insert into general_post(id,member_id,title,created_at,updated_at)
                values(-601,-301,'gallery',now(),now())
                """);
        db.update("""
                insert into upload_file(member_id,target_type,target_id,original_name,stored_path,
                content_type,file_size,sort_order,created_at,updated_at)
                values(-301,'GENERAL_POST_IMAGE',-601,'gallery.png','gallery-test','image/png',10,0,now(),now())
                """);
    }

    @Test
    void contestAcceptsOnlyOwnedPhotosOnce() throws Exception {
        galleryPost();
        var now = PostService.now();
        db.update("insert into contest values('api-test','Monthly','Winter','Light','cover',?,?)",
                now.minusDays(1), now.plusDays(1));
        mvc.perform(get("/contests")).andExpect(status().isOk());
        mvc.perform(get("/contests/api-test/candidates").principal(user))
                .andExpect(jsonPath("$[0].id").value("-601"));
        String entries = "/contests/api-test/entries";
        String json = "{\"postId\":-601}";
        mvc.perform(post(entries).principal(admin).contentType("application/json").content(json))
                .andExpect(status().isForbidden());
        mvc.perform(post(entries).principal(user).contentType("application/json").content(json))
                .andExpect(status().isCreated());
        mvc.perform(post(entries).principal(user).contentType("application/json").content(json))
                .andExpect(status().isConflict());
        mvc.perform(get(entries)).andExpect(jsonPath("$[0].id").value("-601"));
        db.update("update general_post set deleted_at=now() where id=-601");
        mvc.perform(get(entries)).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void studioMembershipAndChat() throws Exception {
        galleryPost();
        db.update("insert into studio values('test-room','Watercolor','Seoul','Intro','cover','Saturday')");
        db.update("insert into studio_work values('test-room',-601,1)");
        String room = "/studios/test-room";
        mvc.perform(get("/studios").param("keyword","Water").param("region","Seoul"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].meeting").value("Saturday"));
        mvc.perform(get("/studios/regions")).andExpect(status().isOk());
        mvc.perform(get(room + "/works")).andExpect(jsonPath("$[0].id").value("-601"));
        mvc.perform(get(room + "/messages").principal(user)).andExpect(status().isForbidden());
        for (int i = 0; i < 2; i++) {
            mvc.perform(put(room + "/membership").principal(user)).andExpect(status().isNoContent());
        }
        mvc.perform(get("/studios").param("joinedOnly","true").principal(user))
                .andExpect(jsonPath("$[0].members").value(1)).andExpect(jsonPath("$[0].joined").value(true));
        mvc.perform(post(room + "/messages").principal(user).contentType("application/json")
                .content("{\"text\":\"hello\"}")).andExpect(status().isCreated());
        mvc.perform(get(room + "/messages").principal(user)).andExpect(jsonPath("$[0].text").value("hello"));
        mvc.perform(delete(room + "/membership").principal(user)).andExpect(status().isNoContent());
        mvc.perform(post(room + "/messages").principal(user).contentType("application/json")
                .content("{\"text\":\"hello\"}")).andExpect(status().isForbidden());
    }

    @Test
    void exhibitionShowsOnlyVisibleWorks() throws Exception {
        galleryPost();
        var today = PostService.now().toLocalDate();
        db.update("insert into exhibition values('test-show','Monthly','Winter','Light','cover',?,?)", today, today);
        db.update("insert into exhibition_work values('test-show',-601,1)");
        mvc.perform(get("/exhibitions").param("activeOnly","true")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 'test-show')]").isNotEmpty());
        mvc.perform(get("/exhibitions/test-show")).andExpect(jsonPath("$.period").isString());
        mvc.perform(get("/exhibitions/test-show/works")).andExpect(jsonPath("$[0].id").value("-601"));
        db.update("update member set deleted_at=now() where id=-301");
        mvc.perform(get("/exhibitions/test-show/works")).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/exhibitions/no-such-show/works")).andExpect(status().isNotFound());
    }

    @Autowired ContentRetention retention;

    @Test
    void removesOnlyExpiredContentAndItsOwnAttachments() {
        var now = java.time.LocalDateTime.of(1900, 2, 1, 3, 30);
        var cutoff = now.minusDays(30);
        db.update("""
                insert into general_post(id,member_id,title,created_at,updated_at,deleted_at) values
                (-710,-301,'expired',now(),now(),?),(-711,-301,'recent',now(),now(),?),
                (-712,-301,'active',now(),now(),null)
                """, cutoff, cutoff.plusSeconds(1));
        db.update("""
                insert into comment(id,general_post_id,member_id,content,created_at,updated_at,deleted_at) values
                (-710,-710,-302,'child',now(),now(),null),(-711,-712,-302,'expired',now(),now(),?)
                """, cutoff);
        db.update("insert into comment_like(member_id,comment_id,created_at,updated_at) values(-301,-710,now(),now())");
        db.update("insert into general_post_like(member_id,general_post_id,created_at,updated_at) values(-302,-710,now(),now())");
        db.update("""
                insert into notice(id,member_id,title,content,created_at,updated_at,deleted_at) values
                (-710,-302,'visible','test',now(),now(),null),(-711,-302,'expired','test',now(),now(),?)
                """, cutoff);
        db.update("insert into faq(id,member_id,title,content,created_at,updated_at,deleted_at) values(-710,-302,'test','test',now(),now(),?)", cutoff);
        for (var type : java.util.List.of("NOTICE_IMAGE", "NOTICE_ATTACHMENT", "GENERAL_POST_IMAGE")) {
            for (int id : new int[]{-710,-711}) {
                db.update("""
                        insert into upload_file(member_id,target_type,target_id,original_name,stored_path,
                                content_type,file_size,created_at,updated_at) values(-301,?,?,'test',?,'image/png',10,now(),now())
                        """, type, id, "retention-" + type + id);
            }
        }
        retention.purge(now);
        retention.purge(now);
        org.assertj.core.api.Assertions.assertThat(db.queryForList(
                "select stored_path from upload_file where target_id in (-710,-711)", String.class))
                .containsExactlyInAnyOrder("retention-GENERAL_POST_IMAGE-711", "retention-NOTICE_IMAGE-710",
                        "retention-NOTICE_ATTACHMENT-710");
        org.assertj.core.api.Assertions.assertThat(db.queryForList(
                "select id from general_post where id between -712 and -710", Long.class))
                .containsExactlyInAnyOrder(-711L,-712L);
        for (String query : java.util.List.of("comment where id in (-710,-711)", "notice where id=-711",
                "faq where id=-710", "comment_like where comment_id=-710", "general_post_like where general_post_id=-710")) {
            org.assertj.core.api.Assertions.assertThat(db.queryForObject("select count(*) from " + query, Long.class)).isZero();
        }
    }

    @Test
    void updatingPhotoOrderAndRemovingOneKeepsOnlyTheSelectedImage() throws Exception {
        galleryPost();
        db.update("""
                insert into upload_file(member_id,target_type,original_name,stored_path,content_type,file_size,created_at,updated_at)
                values(-301,'GENERAL_POST_IMAGE','second.png','second-gallery-test','image/png',10,now(),now())
                """);
        long second = key();
        long first = db.queryForObject("select id from upload_file where stored_path='gallery-test'", Long.class);
        String post = "/posts/-601";
        mvc.perform(put(post).principal(user).contentType("application/json")
                        .content("{\"title\":\"reordered\",\"imageIds\":[" + second + "," + first + "]}"))
                .andExpect(status().isOk());
        mvc.perform(get(post)).andExpect(jsonPath("$.images[0].id").value(second))
                .andExpect(jsonPath("$.images[1].id").value(first));
        mvc.perform(put(post).principal(user).contentType("application/json")
                        .content("{\"title\":\"one\",\"imageIds\":[" + first + "]}"))
                .andExpect(status().isOk());
        mvc.perform(get(post)).andExpect(jsonPath("$.images.length()").value(1))
                .andExpect(jsonPath("$.images[0].id").value(first));
        org.assertj.core.api.Assertions.assertThat(db.queryForObject(
                "select count(*) from upload_file where id=?", Integer.class, second)).isZero();
    }
}
