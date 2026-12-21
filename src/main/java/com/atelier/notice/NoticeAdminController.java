package com.atelier.notice;

import com.atelier.community.RequestMember;
import com.atelier.community.UploadStore;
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
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/notices")
@RequiredArgsConstructor
@Transactional
public class NoticeAdminController {
    private final RequestMember members;
    private final JdbcClient db;
    private final UploadStore uploads;

    record Draft(@NotBlank @Size(max = 100) String title, @NotBlank String content,
                 List<Long> imageIds, @Size(max = 5) List<Long> fileIds) {
        Draft {
            if (imageIds == null) imageIds = List.of();
            if (fileIds == null) fileIds = List.of();
        }
    }
    record Id(long id) {}

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Seoul")).withNano(0);
    }

    private void checkContent(Draft body) {
        if (body.content().getBytes(UTF_8).length > 65535) throw new ResponseStatusException(BAD_REQUEST);
    }

    private void link(long actor, long id, Draft body) {
        uploads.link(actor, UploadStore.Kind.NOTICE_IMAGE, id, body.imageIds());
        uploads.link(actor, UploadStore.Kind.NOTICE_ATTACHMENT, id, body.fileIds());
    }

    @PostMapping
    @ResponseStatus(CREATED)
    public Id create(Principal principal, @Valid @RequestBody Draft body) {
        long actor = members.admin(principal);
        checkContent(body);
        var key = new GeneratedKeyHolder();
        var time = now();
        db.sql("insert into notice(member_id,title,content,created_at,updated_at) values(?,?,?,?,?)")
                .params(actor, body.title().strip(), body.content(), time, time).update(key);
        long id = key.getKey().longValue();
        link(actor, id, body);
        return new Id(id);
    }

    @PutMapping("/{id}")
    public Id edit(Principal principal, @PathVariable long id, @Valid @RequestBody Draft body) {
        long actor = members.admin(principal);
        checkContent(body);
        int count = db.sql("update notice set title=?,content=?,updated_at=? where id=? and deleted_at is null")
                .params(body.title().strip(), body.content(), now(), id).update();
        if (count == 0) throw new ResponseStatusException(NOT_FOUND);
        link(actor, id, body);
        return new Id(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(NO_CONTENT)
    public void delete(Principal principal, @PathVariable long id) {
        members.admin(principal);
        if (db.sql("update notice set deleted_at=?,pin_order=null where id=? and deleted_at is null")
                .params(now(), id).update() == 0) throw new ResponseStatusException(NOT_FOUND);
    }

    @PutMapping("/pins")
    @ResponseStatus(NO_CONTENT)
    public void pin(Principal principal, @RequestBody List<Long> ids) {
        members.admin(principal);
        if (ids.size() > 3 || ids.stream().anyMatch(Objects::isNull) || new HashSet<>(ids).size() != ids.size()) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        db.sql("update notice set pin_order=null where pin_order is not null").update();
        for (int i = 0; i < ids.size(); i++) {
            if (db.sql("update notice set pin_order=? where id=? and deleted_at is null")
                    .params(i + 1, ids.get(i)).update() == 0) throw new ResponseStatusException(NOT_FOUND);
        }
    }
}
