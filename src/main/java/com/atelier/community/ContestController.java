package com.atelier.community;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/contests")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContestController {
    private final JdbcClient db;
    private final RequestMember members;
    private final PostSearch posts;

    record Contest(String id, String label, String title, String description, String cover,
                   LocalDateTime startsAt, LocalDateTime endsAt) {}
    record Entry(@NotNull Long postId) {}

    @GetMapping
    public List<Contest> active() {
        var now = PostService.now();
        return db.sql("select * from contest where starts_at<=? and ends_at>? order by starts_at desc,id")
                .params(now, now).query(Contest.class).list();
    }

    @GetMapping("/{id}")
    public Contest detail(@PathVariable String id) {
        return db.sql("select * from contest where id=?").param(id).query(Contest.class).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @GetMapping("/{id}/entries")
    public List<ScreenResponse.Artwork> entries(@PathVariable String id, Principal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        detail(id);
        return posts.gallery(PostSearch.Gallery.CONTEST, id, members.viewer(principal), page, size);
    }

    @GetMapping("/{id}/candidates")
    public List<ScreenResponse.Artwork> candidates(@PathVariable String id, Principal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        long user = members.require(principal);
        detail(id);
        return posts.gallery(PostSearch.Gallery.OWN, user, user, page, size);
    }

    @PostMapping("/{id}/entries")
    @ResponseStatus(CREATED)
    @Transactional
    public Entry submit(@PathVariable String id, Principal principal, @Valid @RequestBody Entry entry) {
        long user = members.require(principal);
        var contest = detail(id);
        var now = PostService.now();
        if (now.isBefore(contest.startsAt()) || !now.isBefore(contest.endsAt())) {
            throw new ResponseStatusException(CONFLICT, "Contest is closed");
        }
        long owner = db.sql("select member_id from general_post where id=? and deleted_at is null for update")
                .param(entry.postId()).query(Long.class).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (owner != user) throw new ResponseStatusException(FORBIDDEN);
        if (db.sql("select count(*) from upload_file where target_type='GENERAL_POST_IMAGE' and target_id=?")
                .param(entry.postId()).query(Long.class).single() == 0) throw new ResponseStatusException(BAD_REQUEST);
        try {
            db.sql("insert into contest_entry(contest_id,post_id,created_at) values(?,?,?)")
                    .params(id, entry.postId(), now).update();
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(CONFLICT, "Already submitted");
        }
        return entry;
    }
}
