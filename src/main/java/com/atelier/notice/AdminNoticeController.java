package com.atelier.notice;

import com.atelier.common.Auth;
import com.atelier.common.LoginMember;
import com.atelier.file.FileInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/** 공지사항 작성 · 수정 · 삭제 · 고정(관리자만). v1.0은 API만 제공한다. */
@RestController
@RequestMapping("/api/admin/notices")
@RequiredArgsConstructor
public class AdminNoticeController {

    private final NoticeService noticeService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Long>> create(@Auth LoginMember member,
                                                    @RequestParam(required = false) String title,
                                                    @RequestParam(required = false) String content,
                                                    @RequestParam(name = "files", required = false) List<MultipartFile> files) {
        member.requireAdmin();
        long id = noticeService.create(member.id(), title, content, files);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileInfo> uploadImage(@Auth LoginMember member,
                                                @RequestParam("image") MultipartFile image) {
        member.requireAdmin();
        return ResponseEntity.status(HttpStatus.CREATED).body(noticeService.uploadEditorImage(member.id(), image));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> update(@PathVariable long id, @Auth LoginMember member,
                                       @RequestParam(required = false) String title,
                                       @RequestParam(required = false) String content,
                                       @RequestParam(name = "removeFileIds", required = false) List<Long> removeFileIds,
                                       @RequestParam(name = "files", required = false) List<MultipartFile> files) {
        member.requireAdmin();
        noticeService.update(id, member.id(), title, content, removeFileIds, files);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, @Auth LoginMember member) {
        member.requireAdmin();
        noticeService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/pins")
    public ResponseEntity<Void> pin(@Auth LoginMember member, @RequestBody PinRequest body) {
        member.requireAdmin();
        noticeService.pin(body.noticeIds());
        return ResponseEntity.noContent().build();
    }
}
