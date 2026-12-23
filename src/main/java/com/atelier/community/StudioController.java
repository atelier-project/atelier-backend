package com.atelier.community;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/studios")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudioController {
    private final RequestMember members;
    private final PostSearch posts;
    private final StudioMapper mapper;

    record Studio(String id, String name, String region, String description, String image,
                  String meeting, long members, boolean joined, String detailImage) {}
    record Draft(@NotBlank @Size(max = 1000) String text) {}
    record Message(String id, String authorId, String name, String text, LocalDateTime createdAt) {}
    record Sent(String id) {}

    @GetMapping
    public List<Studio> list(Principal principal, @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String region, @RequestParam(defaultValue = "false") boolean joinedOnly) {
        Long viewer = joinedOnly ? Long.valueOf(members.require(principal)) : members.viewer(principal);
        return mapper.search(viewer, keyword.strip(), region.strip(), joinedOnly);
    }

    @GetMapping("/regions")
    public List<String> regions() {
        return mapper.findRegions();
    }

    @GetMapping("/{id}")
    public Studio detail(@PathVariable String id, Principal principal) {
        var studio = mapper.find(id, members.viewer(principal));
        if (studio == null) throw new ResponseStatusException(NOT_FOUND);
        return studio;
    }

    @PutMapping("/{id}/membership")
    @ResponseStatus(NO_CONTENT)
    @Transactional
    public void join(@PathVariable String id, Principal principal) {
        long user = members.require(principal);
        detail(id, principal);
        mapper.join(id, user, PostService.now());
    }

    @DeleteMapping("/{id}/membership")
    @ResponseStatus(NO_CONTENT)
    @Transactional
    public void leave(@PathVariable String id, Principal principal) {
        long user = members.require(principal);
        detail(id, principal);
        mapper.leave(id, user);
    }

    @GetMapping("/{id}/works")
    public List<ScreenResponse.Artwork> gallery(@PathVariable String id, Principal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        detail(id, principal);
        return posts.gallery(PostSearch.Gallery.STUDIO, id, members.viewer(principal), page, size);
    }

    @GetMapping("/{id}/messages")
    public List<Message> messages(@PathVariable String id, Principal principal,
            @RequestParam(required = false) Long after, @RequestParam(required = false) Long before) {
        members.require(principal);
        if (!detail(id, principal).joined()) throw new ResponseStatusException(FORBIDDEN);
        if (after != null && before != null) throw new ResponseStatusException(BAD_REQUEST);
        var messages = after != null ? mapper.messagesAfter(id, after)
                : mapper.messagesBefore(id, before == null ? Long.MAX_VALUE : before);
        return after == null ? messages.reversed() : messages;
    }

    @PostMapping("/{id}/messages")
    @ResponseStatus(CREATED)
    @Transactional
    public Sent send(@PathVariable String id, Principal principal, @Valid @RequestBody Draft draft) {
        long user = members.require(principal);
        if (mapper.lockMembership(id, user) == null) throw new ResponseStatusException(FORBIDDEN);
        var message = new NewStudioMessage(id, user, draft.text().strip(), PostService.now());
        mapper.insertMessage(message);
        return new Sent(message.id.toString());
    }
}
