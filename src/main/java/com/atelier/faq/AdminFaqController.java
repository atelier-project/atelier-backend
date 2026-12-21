package com.atelier.faq;

import com.atelier.common.Auth;
import com.atelier.common.LoginMember;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** FAQ 작성 · 수정 · 삭제(관리자만). v1.0은 API만 제공한다. */
@RestController
@RequestMapping("/api/admin/faqs")
@RequiredArgsConstructor
public class AdminFaqController {

    private final FaqService faqService;

    @PostMapping
    public ResponseEntity<Map<String, Long>> create(@Auth LoginMember member, @RequestBody FaqRequest body) {
        member.requireAdmin();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", faqService.create(member.id(), body)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> update(@PathVariable long id, @Auth LoginMember member,
                                       @RequestBody FaqRequest body) {
        member.requireAdmin();
        faqService.update(id, body);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, @Auth LoginMember member) {
        member.requireAdmin();
        faqService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
