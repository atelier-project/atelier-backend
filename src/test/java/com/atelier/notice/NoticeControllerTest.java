package com.atelier.notice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class NoticeControllerTest {
    @Autowired JdbcTemplate db;
    @Autowired NoticeController controller;

    @Test
    void filtersSortsAndNavigatesVisibleNotices() throws Exception {
        db.update("""
            insert into member(id,nickname,email,phone,password,name,birth_date,created_at,updated_at)
            values(-201,'notice-test','notice@example.invalid','notice-test','unused','test','2000-01-01',now(),now())
            """);
        db.update("""
            insert into notice(id,member_id,title,content,pin_order,created_at,updated_at,deleted_at) values
            (-201,-201,'test%first','a',1,'2025-01-01',now(),null),
            (-202,-201,'test%second','b',null,'2025-01-01 23:59:59',now(),null),
            (-203,-201,'test%hidden','c',null,'2025-01-01',now(),now()),
            (-204,-201,'test-other','d',null,'2025-01-02',now(),null)
            """);
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();
        mvc.perform(get("/notices").param("keyword","test%").param("startDate","2025-01-01")
                        .param("endDate","2025-01-01"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(-201))
                .andExpect(jsonPath("$.content[1].authorName").value("notice-test"));
        mvc.perform(get("/notices/-201")).andExpect(status().isOk())
                .andExpect(jsonPath("$.previous.id").value(-204))
                .andExpect(jsonPath("$.next").doesNotExist());
        mvc.perform(get("/notices/-203")).andExpect(status().isNotFound());
        mvc.perform(get("/notices").param("page","-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/notices")).andExpect(status().isOk());
    }
}
