package com.atelier.file;

import com.atelier.common.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final UploadFileMapper uploadFileMapper;
    private final FileStorage fileStorage;

    /** 게시물 사진 · 공지 사진/첨부파일. download=true면 원래 파일 이름으로 내려받는다. */
    @GetMapping("/{id}")
    public ResponseEntity<Resource> get(@PathVariable long id,
                                        @RequestParam(defaultValue = "false") boolean download) {
        UploadFile file = uploadFileMapper.findById(id);
        if (file == null || !uploadFileMapper.isAccessible(id)) {
            throw ApiException.invalidPage();
        }
        Resource resource = fileStorage.load(file.getStoredPath());
        if (resource == null) {
            throw ApiException.invalidPage();
        }
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header("X-Content-Type-Options", "nosniff");
        if (download) {
            response.header(HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment().filename(file.getOriginalName(), StandardCharsets.UTF_8).build().toString());
        }
        return response.body(resource);
    }
}
