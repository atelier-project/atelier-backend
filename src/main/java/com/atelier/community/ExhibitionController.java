package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/exhibitions")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExhibitionController {
    private final JdbcClient db;
    private final RequestMember members;
    private final PostSearch posts;

    record Exhibition(String id, String kind, String title, String description, String cover,
                      LocalDate startsOn, LocalDate endsOn, String period) {}

    private static final String SELECT = """
            select e.*,concat(date_format(starts_on,'%Y.%m.%d'),' – ',date_format(ends_on,'%Y.%m.%d')) as period
            from exhibition e
            """;

    @GetMapping
    public List<Exhibition> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        if (!activeOnly) return db.sql(SELECT + " order by starts_on desc,id").query(Exhibition.class).list();
        return db.sql(SELECT + " where ? between starts_on and ends_on order by starts_on desc,id")
                .param(PostService.now().toLocalDate()).query(Exhibition.class).list();
    }

    @GetMapping("/{id}")
    public Exhibition detail(@PathVariable String id) {
        return db.sql(SELECT + " where id=?").param(id).query(Exhibition.class).optional()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @GetMapping("/{id}/works")
    public List<ScreenResponse.Artwork> gallery(@PathVariable String id, Principal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        detail(id);
        return posts.gallery(PostSearch.Gallery.EXHIBITION, id, members.viewer(principal), page, size);
    }
}
