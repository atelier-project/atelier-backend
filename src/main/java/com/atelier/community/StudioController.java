package com.atelier.community;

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
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/studios")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudioController {
    private final RequestMember members;
    private final PostSearch posts;
    private final JdbcClient db;

    record Studio(String id, String name, String region, String description, String image,
                  String meeting, long members, boolean joined) {}
    record Draft(@NotBlank @Size(max = 1000) String text) {}
    record Message(String id, String authorId, String name, String text, LocalDateTime createdAt) {}
    record Sent(String id) {}

    private static final String SELECT = """
            select s.*,
              (select count(*) from studio_member sm join member m on m.id=sm.member_id
               where sm.studio_id=s.id and m.deleted_at is null) as members,
              exists(select 1 from studio_member sm where sm.studio_id=s.id and sm.member_id=:viewer) as joined
            from studio s
            """;

    @GetMapping
    public List<Studio> list(Principal principal, @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String region, @RequestParam(defaultValue = "false") boolean joinedOnly) {
        Long viewer = joinedOnly ? Long.valueOf(members.require(principal)) : members.viewer(principal);
        return db.sql(SELECT + """
                where locate(:keyword,s.name)>0 and (:region='' or s.region=:region)
                """ + (joinedOnly ? " having joined=1 " : "") + " order by s.name,s.id")
                .param("viewer", viewer).param("keyword", keyword.strip()).param("region", region.strip())
                .query(Studio.class).list();
    }

    @GetMapping("/regions")
    public List<String> regions() {
        return db.sql("select distinct region from studio order by region").query(String.class).list();
    }

    @GetMapping("/{id}")
    public Studio detail(@PathVariable String id, Principal principal) {
        return db.sql(SELECT + " where s.id=:id").param("id", id).param("viewer", members.viewer(principal))
                .query(Studio.class).optional().orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @PutMapping("/{id}/membership")
    @ResponseStatus(NO_CONTENT)
    @Transactional
    public void join(@PathVariable String id, Principal principal) {
        long user = members.require(principal);
        detail(id, principal);
        db.sql("""
                insert into studio_member(studio_id,member_id,joined_at) values(?,?,?)
                on duplicate key update joined_at=joined_at
                """).params(id, user, PostService.now()).update();
    }

    @DeleteMapping("/{id}/membership")
    @ResponseStatus(NO_CONTENT)
    @Transactional
    public void leave(@PathVariable String id, Principal principal) {
        long user = members.require(principal);
        detail(id, principal);
        db.sql("delete from studio_member where studio_id=? and member_id=?").params(id, user).update();
    }

    @GetMapping("/{id}/works")
    public List<ScreenResponse.Artwork> gallery(@PathVariable String id, Principal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        detail(id, principal);
        return posts.gallery(PostSearch.Gallery.STUDIO, id, members.viewer(principal), page, size);
    }

    @GetMapping("/{id}/messages")
    public List<Message> messages(@PathVariable String id, Principal principal,
            @RequestParam(required = false) Long after, @RequestParam(required = false) Long before) {
        members.require(principal);
        if (!detail(id, principal).joined()) throw new ResponseStatusException(FORBIDDEN);
        if (after != null && before != null) throw new ResponseStatusException(BAD_REQUEST);
        var messages = db.sql("""
                select msg.id,msg.member_id as authorId,m.nickname as name,msg.content as text,msg.created_at
                from studio_message msg join member m on m.id=msg.member_id
                where msg.studio_id=? and m.deleted_at is null
                """ + (after != null ? " and msg.id>? order by msg.id asc" : " and msg.id<? order by msg.id desc")
                + " limit 50").params(id, after != null ? after : before == null ? Long.MAX_VALUE : before)
                .query(Message.class).list();
        return after == null ? messages.reversed() : messages;
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(CREATED)
    @Transactional
    public Sent send(@PathVariable String id, Principal principal, @Valid @RequestBody Draft draft) {
        long user = members.require(principal);
        if (db.sql("select member_id from studio_member where studio_id=? and member_id=? for update")
                .params(id, user).query(Long.class).optional().isEmpty()) throw new ResponseStatusException(FORBIDDEN);
        var key = new GeneratedKeyHolder();
        db.sql("insert into studio_message(studio_id,member_id,content,created_at) values(?,?,?,?)")
                .params(id, user, draft.text().strip(), PostService.now()).update(key);
        return new Sent(key.getKey().toString());
    }
}
