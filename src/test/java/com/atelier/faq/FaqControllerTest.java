package com.atelier.faq;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class FaqControllerTest {
    @Autowired JdbcTemplate db;
    @Autowired FaqController controller;

    @Test
    void listsActiveQuestionsInCreationOrderEvenAfterAuthorWithdrawal() {
        db.update("""
            insert into member(id,nickname,email,phone,password,name,birth_date,created_at,updated_at,deleted_at)
            values(-101,'faq-test','faq@example.invalid','faq-test','unused','test','2000-01-01',now(),now(),now())
            """);
        db.update("""
            insert into faq(id,member_id,title,content,created_at,updated_at,deleted_at) values
            (-101,-101,'first','a','2025-01-01',now(),null),
            (-102,-101,'second','b','2025-01-02',now(),null),
            (-103,-101,'hidden','c','2025-01-03',now(),now())
            """);
        assertThat(controller.list()).extracting(FaqController.Answer::id)
                .containsSubsequence(-101L, -102L).doesNotContain(-103L);
    }
}
