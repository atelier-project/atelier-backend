package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.security.Principal;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequiredArgsConstructor
@EnableScheduling
public class UploadController {
    private final RequestMember members;
    private final UploadStore store;

    @PostMapping("/posts/images")
    @ResponseStatus(CREATED)
    public UploadStore.Uploaded image(Principal principal, @RequestParam MultipartFile file) throws IOException {
        Long member = members.viewer(principal);
        if (member == null) throw new ResponseStatusException(UNAUTHORIZED);
        return store.upload(member, UploadStore.Kind.GENERAL_POST_IMAGE, file);
    }

    @PostMapping("/notices/files")
    @ResponseStatus(CREATED)
    public UploadStore.Uploaded upload(Principal principal, @RequestParam MultipartFile file,
                                      @RequestParam(defaultValue = "false") boolean image) throws IOException {
        return store.upload(members.admin(principal),
                image ? UploadStore.Kind.NOTICE_IMAGE : UploadStore.Kind.NOTICE_ATTACHMENT, file);
    }

    @GetMapping("/posts/{id}/images/{fileId}")
    public ResponseEntity<Resource> image(@PathVariable long id, @PathVariable long fileId) {
        return store.download(id, fileId, false);
    }

    @GetMapping("/notices/{id}/files/{fileId}")
    public ResponseEntity<Resource> file(@PathVariable long id, @PathVariable long fileId) {
        return store.download(id, fileId, true);
    }
}
