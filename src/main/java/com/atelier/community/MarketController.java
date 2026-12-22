package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequiredArgsConstructor
public class MarketController {
    private final MarketMapper market;
    private final PostSearch posts;

    record Entry(MarketMapper.Listing listing, ScreenResponse.Artwork post) {}

    @GetMapping("/market/listings")
    @Transactional(readOnly = true)
    public List<Entry> listings(@RequestParam(defaultValue = "0") int page) {
        Map<String, MarketMapper.Listing> details = market.findVisible().stream()
                .collect(Collectors.toMap(entry -> Long.toString(entry.postId()), Function.identity()));
        return posts.gallery(PostSearch.Gallery.MARKET, null, null, page, 100).stream()
                .map(post -> new Entry(details.get(post.id()), post))
                .toList();
    }
}
