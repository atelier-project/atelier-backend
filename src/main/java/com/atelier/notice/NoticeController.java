package com.atelier.notice;

import com.atelier.common.Auth;
import com.atelier.common.LoginMember;
import com.atelier.common.PageResponse;
import com.atelier.common.ViewTracker;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 공지사항 조회(비회원 포함 누구나). 첨부파일은 GET /api/files/{id}?download=true. */
@RestController
@RequestMapping("/api/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @GetMapping
    public PageResponse<NoticeListItem> list(@RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        return noticeService.list(page, size);
    }

    @GetMapping("/{id}")
    public NoticeDetail detail(@PathVariable long id, @Auth(required = false) LoginMember viewer,
                               HttpServletRequest request) {
        return noticeService.detail(id, ViewTracker.viewerKey(request, viewer));
    }
}
