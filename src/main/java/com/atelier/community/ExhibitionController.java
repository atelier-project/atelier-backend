package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/exhibitions")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExhibitionController {
    private final ExhibitionMapper mapper;
    private final RequestMember members;
    private final PostSearch posts;

    record Exhibition(String id, String kind, String title, String description, String cover,
                      LocalDate startsOn, LocalDate endsOn, String period) {}

    @GetMapping
    public List<Exhibition> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return mapper.findAll(activeOnly ? PostService.now().toLocalDate() : null);
    }

    @GetMapping("/{id}")
    public Exhibition detail(@PathVariable String id) {
        var exhibition = mapper.find(id);
        if (exhibition == null) throw new ResponseStatusException(NOT_FOUND);
        return exhibition;
    }

    @GetMapping("/{id}/works")
    public List<ScreenResponse.Artwork> gallery(@PathVariable String id, Principal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        detail(id);
        return posts.gallery(PostSearch.Gallery.EXHIBITION, id, members.viewer(principal), page, size);
    }
}
