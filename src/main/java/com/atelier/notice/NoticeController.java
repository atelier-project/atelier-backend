package com.atelier.notice;

import com.atelier.community.DailyViews;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/notices")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticeController {
    private final NoticeRepository notices;
    private final DailyViews views;

    record Page(List<NoticeRepository.Summary> content, long totalElements, long totalPages) {}

    @GetMapping
    public Page list(@RequestParam(defaultValue = "0") int page,
                     @RequestParam(defaultValue = "10") int size,
                     @RequestParam(defaultValue = "") String keyword,
                     @RequestParam(required = false) LocalDate startDate,
                     @RequestParam(required = false) LocalDate endDate) {
        if (page < 0 || !List.of(10, 20, 50).contains(size)
                || (startDate != null && endDate != null && startDate.isAfter(endDate))) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        var start = startDate == null ? null : startDate.atStartOfDay();
        var end = endDate == null || !endDate.isBefore(LocalDate.of(9999, 12, 31))
                ? null : endDate.plusDays(1).atStartOfDay();
        long total = notices.countMatches(keyword, start, end);
        return new Page(notices.search(keyword, start, end, size, (long) page * size),
                total, (total + size - 1) / size);
    }

    record Link(long id, String title) {}
    record Attachment(long id, String name) {}
    record Image(String url, String alt) {}
    record Detail(long id, String title, String content, LocalDateTime createdAt,
                  LocalDateTime updatedAt, int views, Integer pinOrder, List<Attachment> files,
                  List<Image> images, Link previous, Link next) {}

    @GetMapping("/{id}")
    @Transactional
    public Detail detail(@PathVariable long id, HttpServletRequest request) {
        var notice = notices.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        var links = notices.neighbors(id);
        var uploads = notices.uploads(id);
        var files = uploads.stream().filter(u -> u.getType().equals("NOTICE_ATTACHMENT"))
                .map(u -> new Attachment(u.getId(), u.getName())).toList();
        var images = uploads.stream().filter(u -> u.getType().equals("NOTICE_IMAGE"))
                .map(u -> new Image(org.springframework.web.servlet.support.ServletUriComponentsBuilder
                        .fromCurrentRequestUri().path("/files/{file}").buildAndExpand(u.getId()).toUriString(),
                        u.getName())).toList();
        return new Detail(id, notice.title, notice.content, notice.createdAt, notice.updatedAt,
                notice.viewCount + (views.count(DailyViews.Target.NOTICE, id, request) ? 1 : 0), notice.pinOrder, files, images,
                links.getPreviousId() == null ? null : new Link(links.getPreviousId(), links.getPreviousTitle()),
                links.getNextId() == null ? null : new Link(links.getNextId(), links.getNextTitle()));
    }
}
