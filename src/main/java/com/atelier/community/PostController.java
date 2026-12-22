package com.atelier.community;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/posts")
@RequiredArgsConstructor
public class PostController {
    private final PostService posts;
    private final PostSearch search;
    private final PostReader reader;
    private final CommentService comments;
    private final LikeService likes;
    private final RequestMember members;
    private final DailyViews views;

    enum Format { raw, screen }

    record Draft(String title, String description, List<@NotNull Long> imageIds) {
        List<Long> images() { return imageIds == null ? List.of() : imageIds; }
    }
    record Message(String content) {}
    record Id(long id) {}

    private boolean popular(String sort) {
        return switch (sort) {
            case "latest" -> false;
            case "popular", "likes" -> true;
            default -> throw new ResponseStatusException(BAD_REQUEST);
        };
    }

    @GetMapping
    @Transactional(readOnly = true)
    public Object list(Principal principal, @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "false") boolean multiplePhotos,
            @RequestParam(defaultValue = "false") boolean popularOnly,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "false") boolean paged,
            @RequestParam(defaultValue = "raw") Format format) {
        var filter = new PostSearch.Filter(keyword, sort, multiplePhotos ? 2 : 0, popularOnly);
        var result = search.search(filter, page, size == null ? 24 : size, members.viewer(principal));
        if (format == Format.screen) return ScreenResponse.page(result);
        return paged || size != null ? result : result.content();
    }

    @GetMapping("/{id}")
    @Transactional
    public Object detail(@PathVariable long id, HttpServletRequest request,
                         @RequestParam(defaultValue = "raw") Format format) {
        var post = reader.detail(id, members.viewer(request.getUserPrincipal()));
        if (views.count(DailyViews.Target.POST, id, request)) post = post.withView();
        return format == Format.screen ? ScreenResponse.artwork(post) : post;
    }

    @PostMapping
    @ResponseStatus(CREATED)
    public Id create(Principal principal, @Valid @RequestBody Draft body) {
        return new Id(posts.save(members.viewer(principal), null, body.title(), body.description(), body.images()));
    }

    @PutMapping("/{id}")
    public Id update(Principal principal, @PathVariable long id, @Valid @RequestBody Draft body) {
        return new Id(posts.save(members.viewer(principal), id, body.title(), body.description(), body.images()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(NO_CONTENT)
    public void delete(Principal principal, @PathVariable long id) {
        posts.delete(members.viewer(principal), id);
    }

    @GetMapping("/{id}/comments")
    public List<?> replies(Principal principal, @PathVariable long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "raw") Format format) {
        var replies = comments.list(id, members.viewer(principal), page, popular(sort));
        return format == Format.screen ? replies.stream().map(ScreenResponse::comment).toList() : replies;
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(CREATED)
    public Id comment(Principal principal, @PathVariable long id, @RequestBody Message body) {
        return new Id(comments.save(members.viewer(principal), id, null, body.content()));
    }

    @PutMapping("/{id}/comments/{commentId}")
    public Id editComment(Principal principal, @PathVariable long id, @PathVariable long commentId,
                          @RequestBody Message body) {
        return new Id(comments.save(members.viewer(principal), id, commentId, body.content()));
    }

    @DeleteMapping("/{id}/comments/{commentId}")
    @ResponseStatus(NO_CONTENT)
    public void removeComment(Principal principal, @PathVariable long id, @PathVariable long commentId) {
        comments.delete(members.viewer(principal), id, commentId);
    }

    @RequestMapping(value = "/{id}/like", method = {RequestMethod.PUT, RequestMethod.DELETE})
    @ResponseStatus(NO_CONTENT)
    public void postLike(HttpServletRequest request, @PathVariable long id) {
        likes.setPostLike(members.viewer(request.getUserPrincipal()), id, request.getMethod().equals("PUT"));
    }

    @RequestMapping(value = "/{id}/comments/{commentId}/like", method = {RequestMethod.PUT, RequestMethod.DELETE})
    @ResponseStatus(NO_CONTENT)
    public void commentLike(HttpServletRequest request, @PathVariable long id, @PathVariable long commentId) {
        likes.setCommentLike(members.viewer(request.getUserPrincipal()), id, commentId, request.getMethod().equals("PUT"));
    }
}
