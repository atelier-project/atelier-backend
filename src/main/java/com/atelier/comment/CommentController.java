package com.atelier.comment;

import com.atelier.common.Auth;
import com.atelier.common.LoginMember;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping("/posts/{postId}/comments")
    public ResponseEntity<Map<String, Long>> create(@PathVariable long postId, @Auth LoginMember member,
                                                    @RequestBody CommentRequest request) {
        long id = commentService.create(postId, member.id(), request.content());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    /** sort: latest(기본) | popular */
    @GetMapping("/posts/{postId}/comments")
    public CommentPage list(@PathVariable long postId,
                            @RequestParam(defaultValue = "latest") String sort,
                            @RequestParam(defaultValue = "0") int page,
                            @Auth(required = false) LoginMember viewer) {
        return commentService.list(postId, "popular".equals(sort), page, viewer);
    }

    @PutMapping("/comments/{id}")
    public ResponseEntity<Void> update(@PathVariable long id, @Auth LoginMember member,
                                       @RequestBody CommentRequest request) {
        commentService.update(id, member.id(), request.content());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/comments/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, @Auth LoginMember member) {
        commentService.delete(id, member);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/comments/{id}/like")
    public ResponseEntity<Void> like(@PathVariable long id, @Auth LoginMember member) {
        commentService.like(id, member.id());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/comments/{id}/like")
    public ResponseEntity<Void> unlike(@PathVariable long id, @Auth LoginMember member) {
        commentService.unlike(id, member.id());
        return ResponseEntity.noContent().build();
    }
}
