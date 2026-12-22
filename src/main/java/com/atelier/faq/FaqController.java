package com.atelier.faq;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.RequiredArgsConstructor;
import java.time.LocalDateTime;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Entity
class Faq {
    @Id Long id;
    String title;
    String content;
    LocalDateTime createdAt;
    LocalDateTime deletedAt;
}

interface FaqRepository extends Repository<Faq, Long> {
    List<FaqController.Answer> findByDeletedAtIsNullOrderByCreatedAtAscIdAsc();
}

@RestController
@RequiredArgsConstructor
public class FaqController {
    private final FaqRepository repository;

    public record Answer(long id, String title, String content) {}

    @GetMapping("/faqs")
    public List<Answer> list() {
        return repository.findByDeletedAtIsNullOrderByCreatedAtAscIdAsc();
    }
}
