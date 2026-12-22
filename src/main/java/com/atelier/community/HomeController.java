package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/home")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HomeController {
    private final RequestMember members;
    private final PostSearch posts;
    private final JdbcClient db;

    @GetMapping("/feed")
    public ScreenResponse.Page feed(Principal principal, @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "4") int size) {
        return ScreenResponse.page(posts.search(new PostSearch.Filter("", "latest", 0, false),
                page, size, members.viewer(principal)));
    }

    @GetMapping("/highlights")
    public List<ScreenResponse.Artwork> highlights(Principal principal) {
        return ScreenResponse.page(posts.search(new PostSearch.Filter("", "likes", 1, false),
                0, 10, members.viewer(principal))).content();
    }

    record Preview(String id, String title, String image) {}
    record Artist(String id, String name, long workCount, List<Preview> previewWorks) {}

    @GetMapping("/artists")
    public List<Artist> artists() {
        Map<String, Artist> artists = new LinkedHashMap<>();
        db.sql("""
                with ranked as (
                  select m.id as author,m.nickname,p.id,p.title,p.created_at,
                         row_number() over(partition by m.id order by p.created_at desc,p.id desc) as pos,
                         count(*) over(partition by m.id) as works,
                         (select f.id from upload_file f where f.target_type='GENERAL_POST_IMAGE'
                          and f.target_id=p.id order by f.sort_order,f.id limit 1) as photo
                  from general_post p join member m on m.id=p.member_id
                  where p.deleted_at is null and m.deleted_at is null and exists
                      (select 1 from upload_file f where f.target_type='GENERAL_POST_IMAGE' and f.target_id=p.id)
                ), featured as (
                  select author,created_at,id from ranked where pos=1 order by created_at desc,id desc limit 5
                )
                select r.* from ranked r join featured f on f.author=r.author where r.pos<=3
                order by f.created_at desc,f.id desc,r.pos
                """).query(rs -> {
            String id = rs.getString("author");
            if (!artists.containsKey(id)) {
                artists.put(id, new Artist(id, rs.getString("nickname"), rs.getLong("works"), new ArrayList<>()));
            }
            String post = rs.getString("id");
            artists.get(id).previewWorks().add(new Preview(post, rs.getString("title"),
                    ScreenResponse.url("/posts/" + post + "/images/" + rs.getLong("photo"))));
        });
        return List.copyOf(artists.values());
    }
}
