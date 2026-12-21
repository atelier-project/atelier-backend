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
}
