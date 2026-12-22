package com.atelier.faq;

import com.atelier.community.RequestMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/faqs")
@RequiredArgsConstructor
@Transactional
public class FaqAdminController {
    private final RequestMember members;
    private final JdbcClient db;

    record Draft(@NotBlank @Size(max = 100) String title, @NotBlank @Size(max = 1000) String content) {}
    record Id(long id) {}

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Seoul")).withNano(0);
    }

    @PostMapping
    @ResponseStatus(CREATED)
    public Id create(Principal principal, @Valid @RequestBody Draft body) {
        long actor = members.admin(principal);
        var key = new GeneratedKeyHolder();
        var time = now();
        db.sql("insert into faq(member_id,title,content,created_at,updated_at) values(?,?,?,?,?)")
                .params(actor, body.title().strip(), body.content().strip(), time, time).update(key);
        return new Id(key.getKey().longValue());
    }

    @PutMapping("/{id}")
    public Id edit(Principal principal, @PathVariable long id, @Valid @RequestBody Draft body) {
        members.admin(principal);
        int count = db.sql("update faq set title=?,content=?,updated_at=? where id=? and deleted_at is null")
                .params(body.title().strip(), body.content().strip(), now(), id).update();
        if (count == 0) throw new ResponseStatusException(NOT_FOUND);
        return new Id(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(NO_CONTENT)
    public void delete(Principal principal, @PathVariable long id) {
        members.admin(principal);
        if (db.sql("update faq set deleted_at=? where id=? and deleted_at is null")
                .params(now(), id).update() == 0) throw new ResponseStatusException(NOT_FOUND);
    }
}
