package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.*;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class PostSearch {
    private final JdbcClient db;

    record Filter(String keyword, String sort, int minimumPhotos, boolean popularOnly) {}
    record Page(List<PostReader.Artwork> content, long totalElements, long totalPages,
                boolean hasNext, int page, int size) {}

    private static final String LIKES = """
            (select count(*) from general_post_like l join member a on a.id=l.member_id
             where l.general_post_id=p.id and a.deleted_at is null)
            """;
    private static final String SELECT = """
            select p.id,p.title,p.content,p.member_id,p.created_at,p.updated_at,p.view_count,
                   m.nickname,m.profile_image_path,
                   (select count(*) from comment c join member a on a.id=c.member_id
                    where c.general_post_id=p.id and c.deleted_at is null and a.deleted_at is null) as comments,
                   exists(select 1 from general_post_like l join member a on a.id=l.member_id
                    where l.general_post_id=p.id and a.deleted_at is null and a.id=:viewer) as liked,
            """ + LIKES + " as likes ";
    private static final String VISIBLE = """
            from general_post p join member m on m.id=p.member_id
            where p.deleted_at is null and m.deleted_at is null
            """;

    Page search(Filter filter, int page, int size, Long viewer) {
        if (page < 0 || size < 1 || size > 100 || filter.keyword().length() > 2000) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        String order = switch (filter.sort()) {
            case "latest" -> "";
            case "likes", "popular" -> "likes desc, ";
            case "views" -> "p.view_count desc, ";
            default -> throw new ResponseStatusException(BAD_REQUEST);
        };
        var params = new HashMap<String, Object>();
        var where = new StringBuilder(VISIBLE);
        if (filter.minimumPhotos() > 0) {
            where.append("""
                    and (select count(*) from upload_file f where f.target_type='GENERAL_POST_IMAGE'
                         and f.target_id=p.id) >= :minimum
                    """);
            params.put("minimum", filter.minimumPhotos());
        }
        if (filter.popularOnly()) where.append(" and ").append(LIKES).append(" > 0 ");
        String normalized = Normalizer.normalize(filter.keyword().strip(), Normalizer.Form.NFC);
        for (String term : new LinkedHashSet<>(Arrays.asList(normalized.split("(?U)\\s+")))) {
            if (term.isEmpty()) continue;
            String key = "word" + params.size();
            where.append(" and locate(:").append(key)
                    .append(",concat_ws(' ',p.title,p.content,m.nickname)) > 0 ");
            params.put(key, term);
        }
        long total = db.sql("select count(*) " + where).params(params).query(Long.class).single();
        long offset = (long) page * size;
        params.put("viewer", viewer);
        params.put("limit", size);
        params.put("offset", offset);
        String sql = SELECT + where + " order by " + order + "p.created_at desc,p.id desc limit :limit offset :offset";
        var content = offset >= total ? List.<PostReader.Artwork>of() : fetch(sql, params);
        return new Page(content, total, (total + size - 1) / size, offset + size < total, page, size);
    }

    enum Gallery {
        CONTEST("join contest_entry g on g.post_id=p.id where g.contest_id=:key", "g.created_at desc"),
        STUDIO("join studio_work g on g.post_id=p.id where g.studio_id=:key", "g.sort_order"),
        EXHIBITION("join exhibition_work g on g.post_id=p.id where g.exhibition_id=:key", "g.sort_order"),
        OWN("where p.member_id=:key", "p.created_at desc");

        final String condition;
        final String order;

        Gallery(String condition, String order) {
            this.condition = condition;
            this.order = order;
        }
    }

    List<ScreenResponse.Artwork> gallery(Gallery gallery, Object key, Long viewer, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(BAD_REQUEST);
        var params = new HashMap<String, Object>();
        params.put("key", key);
        params.put("viewer", viewer);
        params.put("limit", size);
        params.put("offset", (long) page * size);
        String sql = SELECT + " from general_post p join member m on m.id=p.member_id " + gallery.condition + """
                 and p.deleted_at is null and m.deleted_at is null
                 and exists(select 1 from upload_file f where f.target_type='GENERAL_POST_IMAGE' and f.target_id=p.id)
                 order by
                """ + gallery.order + ",p.id desc limit :limit offset :offset";
        return fetch(sql, params).stream().map(ScreenResponse::artwork).toList();
    }

    private List<PostReader.Artwork> fetch(String sql, Map<String, Object> params) {
        // Load all photos for the page in one query, preserving each gallery's order.
        Map<Long, List<PostReader.Image>> galleries = new LinkedHashMap<>();
        var rows = db.sql(sql).params(params).query((rs, row) -> {
            long id = rs.getLong("id");
            var images = new ArrayList<PostReader.Image>();
            galleries.put(id, images);
            return new PostReader.Artwork(id, rs.getString("title"), rs.getString("content"),
                    rs.getLong("member_id"), rs.getString("nickname"), rs.getString("profile_image_path"),
                    rs.getObject("created_at", LocalDateTime.class), rs.getObject("updated_at", LocalDateTime.class),
                    rs.getInt("view_count"), rs.getLong("likes"), rs.getBoolean("liked"), rs.getLong("comments"), images);
        }).list();
        if (!rows.isEmpty()) {
            db.sql("""
                    select target_id,id,original_name from upload_file
                    where target_type='GENERAL_POST_IMAGE' and target_id in (:ids)
                    order by target_id,sort_order,id
                    """).param("ids", galleries.keySet()).query(rs -> {
                long post = rs.getLong("target_id");
                long id = rs.getLong("id");
                galleries.get(post).add(new PostReader.Image(id, rs.getString("original_name"),
                        "/posts/" + post + "/images/" + id));
            });
        }
        return rows;
    }
}
