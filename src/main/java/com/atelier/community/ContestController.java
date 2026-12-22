package com.atelier.community;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/contests")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContestController {
    private final ContestMapper mapper;
    private final RequestMember members;
    private final PostSearch posts;

    record Contest(String id, String label, String title, String description, String cover,
                   LocalDateTime startsAt, LocalDateTime endsAt) {}
    record Entry(@NotNull Long postId) {}

    @GetMapping
    public List<Contest> active() {
        return mapper.findActive(PostService.now());
    }

    @GetMapping("/{id}")
    public Contest detail(@PathVariable String id) {
        var contest = mapper.find(id);
        if (contest == null) throw new ResponseStatusException(NOT_FOUND);
        return contest;
    }

    @GetMapping("/{id}/entries")
    public List<ScreenResponse.Artwork> entries(@PathVariable String id, Principal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        detail(id);
        return posts.gallery(PostSearch.Gallery.CONTEST, id, members.viewer(principal), page, size);
    }

    @GetMapping("/{id}/candidates")
    public List<ScreenResponse.Artwork> candidates(@PathVariable String id, Principal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        long user = members.require(principal);
        detail(id);
        return posts.gallery(PostSearch.Gallery.OWN, user, user, page, size);
    }

    @PostMapping("/{id}/entries")
    @ResponseStatus(CREATED)
    @Transactional
    public Entry submit(@PathVariable String id, Principal principal, @Valid @RequestBody Entry entry) {
        long user = members.require(principal);
        var contest = detail(id);
        var now = PostService.now();
        if (now.isBefore(contest.startsAt()) || !now.isBefore(contest.endsAt())) {
            throw new ResponseStatusException(CONFLICT, "Contest is closed");
        }
        Long owner = mapper.lockPostOwner(entry.postId());
        if (owner == null) throw new ResponseStatusException(NOT_FOUND);
        if (owner != user) throw new ResponseStatusException(FORBIDDEN);
        if (mapper.countPhotos(entry.postId()) == 0) throw new ResponseStatusException(BAD_REQUEST);
        try {
            mapper.insertEntry(id, entry.postId(), now);
        } catch (DuplicateKeyException e) {
            throw new ResponseStatusException(CONFLICT, "Already submitted");
        }
        return entry;
    }
}
