package com.atelier.faq;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class FaqController {
    private final FaqMapper faqs;

    public record Answer(long id, String title, String content) {}

    @GetMapping("/faqs")
    public List<Answer> list() {
        return faqs.findActive();
    }
}
