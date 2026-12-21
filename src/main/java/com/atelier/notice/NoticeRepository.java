package com.atelier.notice;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

interface NoticeRepository extends Repository<Notice, Long> {
    String ORDER = "n.pin_order is null, n.pin_order, n.created_at desc, n.id desc";
    String FILTER = """
            from notice n where n.deleted_at is null
              and locate(:keyword, n.title) > 0
              and (:start is null or n.created_at >= :start)
              and (:end is null or n.created_at < :end)
            """;

    @Query(value = "select count(*) " + FILTER, nativeQuery = true)
    long countMatches(String keyword, LocalDateTime start, LocalDateTime end);

    @Query(value = """
            select n.id, n.title, n.created_at as createdAt, n.view_count as views,
                   n.pin_order as pinOrder,
                   (select nickname from member where id=n.member_id and deleted_at is null) as authorName,
                   (select count(*) from upload_file where target_type='NOTICE_ATTACHMENT'
                       and target_id=n.id) as attachmentCount
            """ + FILTER + " order by " + ORDER + " limit :size offset :offset", nativeQuery = true)
    List<Summary> search(String keyword, LocalDateTime start, LocalDateTime end, int size, long offset);

    interface Summary {
        long getId();
        String getTitle();
        LocalDateTime getCreatedAt();
        int getViews();
        Integer getPinOrder();
        String getAuthorName();
        long getAttachmentCount();
    }

    Optional<Notice> findByIdAndDeletedAtIsNull(long id);

    @Query(value = """
            select * from (
                select n.id, lead(n.id) over w as previousId, lead(n.title) over w as previousTitle,
                       lag(n.id) over w as nextId, lag(n.title) over w as nextTitle
                from notice n where n.deleted_at is null
                window w as (order by
            """ + ORDER + ")) links where links.id=:id", nativeQuery = true)
    Neighbors neighbors(long id);

    interface Neighbors {
        Long getPreviousId();
        String getPreviousTitle();
        Long getNextId();
        String getNextTitle();
    }

    @Query(value = """
            select id, original_name as name, target_type as type, stored_path as path
            from upload_file where target_id=:id and target_type in ('NOTICE_ATTACHMENT','NOTICE_IMAGE')
            order by sort_order, id
            """, nativeQuery = true)
    List<Upload> uploads(long id);

    interface Upload {
        long getId();
        String getName();
        String getType();
        String getPath();
    }
}
