package com.atelier.community;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/posts/ai-draft")
@RequiredArgsConstructor
public class AiDraftController {
    private final RequestMember members;
    private final AiDraftService drafts;

    @PostMapping
    AiDraftService.Draft suggest(HttpServletRequest request, @RequestParam MultipartFile image,
                                @RequestParam AiDraftService.Kind kind) throws IOException {
        long member = members.require(request.getUserPrincipal());
        return drafts.suggest(member, kind, image);
    }
}
