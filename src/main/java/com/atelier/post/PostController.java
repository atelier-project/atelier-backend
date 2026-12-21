package com.atelier.post;

import com.atelier.common.Auth;
import com.atelier.common.LoginMember;
import com.atelier.common.SliceResponse;
import com.atelier.common.ViewTracker;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Long>> create(@Auth LoginMember member,
                                                    @RequestParam(required = false) String title,
                                                    @RequestParam(required = false) String content,
                                                    @RequestParam(name = "images", required = false) List<MultipartFile> images) {
        long id = postService.create(member.id(), title, content, images);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @GetMapping
    public SliceResponse<PostListItem> list(@RequestParam(required = false) Long cursor,
                                            @Auth(required = false) LoginMember viewer) {
        return postService.list(cursor, viewer);
    }

    @GetMapping("/{id}")
    public PostDetail detail(@PathVariable long id, @Auth(required = false) LoginMember viewer,
                             HttpServletRequest request) {
        return postService.detail(id, viewer, ViewTracker.viewerKey(request, viewer));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> update(@PathVariable long id, @Auth LoginMember member,
                                       @RequestParam(required = false) String title,
                                       @RequestParam(required = false) String content,
                                       @RequestParam(name = "removeImageIds", required = false) List<Long> removeImageIds,
                                       @RequestParam(name = "images", required = false) List<MultipartFile> images) {
        postService.update(id, member.id(), title, content, removeImageIds, images);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id, @Auth LoginMember member) {
        postService.delete(id, member);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/like")
    public ResponseEntity<Void> like(@PathVariable long id, @Auth LoginMember member) {
        postService.like(id, member.id());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/like")
    public ResponseEntity<Void> unlike(@PathVariable long id, @Auth LoginMember member) {
        postService.unlike(id, member.id());
        return ResponseEntity.noContent().build();
    }
}
