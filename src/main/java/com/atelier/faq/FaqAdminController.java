package com.atelier.faq;

import com.atelier.community.RequestMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/faqs")
@RequiredArgsConstructor
@Transactional
public class FaqAdminController {
    private final RequestMember members;
    private final FaqMapper faqs;

    record Draft(@NotBlank @Size(max = 100) String title, @NotBlank @Size(max = 1000) String content) {}
    record Id(long id) {}

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("Asia/Seoul")).withNano(0);
    }

    @PostMapping
    @ResponseStatus(CREATED)
    public Id create(Principal principal, @Valid @RequestBody Draft body) {
        long actor = members.admin(principal);
        var faq = new NewFaq(actor, body.title().strip(), body.content().strip(), now());
        faqs.insert(faq);
        return new Id(faq.id);
    }

    @PutMapping("/{id}")
    public Id edit(Principal principal, @PathVariable long id, @Valid @RequestBody Draft body) {
        members.admin(principal);
        int count = faqs.update(id, body.title().strip(), body.content().strip(), now());
        if (count == 0) throw new ResponseStatusException(NOT_FOUND);
        return new Id(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(NO_CONTENT)
    public void delete(Principal principal, @PathVariable long id) {
        members.admin(principal);
        if (faqs.softDelete(id, now()) == 0) throw new ResponseStatusException(NOT_FOUND);
    }
}
