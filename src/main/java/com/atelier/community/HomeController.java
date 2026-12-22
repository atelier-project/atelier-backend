package com.atelier.community;

import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/home")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HomeController {
    private final RequestMember members;
    private final PostSearch posts;
    private final HomeMapper mapper;

    @GetMapping("/feed")
    public ScreenResponse.Page feed(Principal principal, @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "4") int size) {
        return ScreenResponse.page(posts.search(new PostSearch.Filter("", "latest", 0, false),
                page, size, members.viewer(principal)));
    }

    @GetMapping("/highlights")
    public List<ScreenResponse.Artwork> highlights(Principal principal) {
        return ScreenResponse.page(posts.search(new PostSearch.Filter("", "likes", 1, false),
                0, 10, members.viewer(principal))).content();
    }

    record Preview(String id, String title, String image) {}
    record Artist(String id, String name, long workCount, List<Preview> previewWorks) {}

    @GetMapping("/artists")
    public List<Artist> artists() {
        Map<String, Artist> artists = new LinkedHashMap<>();
        for (var row : mapper.findFeaturedArtistWorks()) {
            var artist = artists.computeIfAbsent(row.author(),
                    id -> new Artist(id, row.nickname(), row.works(), new ArrayList<>()));
            artist.previewWorks().add(new Preview(row.id(), row.title(),
                    ScreenResponse.url("/posts/" + row.id() + "/images/" + row.photo())));
        }
        return List.copyOf(artists.values());
    }
}
