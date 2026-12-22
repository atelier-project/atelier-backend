package com.atelier.community;

import java.util.Map;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Arrays;
import java.util.ArrayList;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class PostSearch {
    private final PostMapper mapper;

    record Filter(String keyword, String sort, int minimumPhotos, boolean popularOnly) {}
    record Page(List<PostReader.Artwork> content, long totalElements, long totalPages,
                boolean hasNext, int page, int size) {}

    Page search(Filter filter, int page, int size, Long viewer) {
        if (page < 0 || size < 1 || size > 100 || filter.keyword().length() > 2000) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        if (!List.of("latest", "likes", "popular", "views").contains(filter.sort())) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        String normalized = Normalizer.normalize(filter.keyword().strip(), Normalizer.Form.NFC);
        var terms = new LinkedHashSet<>(Arrays.asList(normalized.split("(?U)\\s+"))).stream()
                .filter(term -> !term.isEmpty()).toList();
        long total = mapper.count(filter, terms);
        long offset = (long) page * size;
        var content = offset >= total ? List.<PostReader.Artwork>of()
                : assemble(mapper.search(filter, terms, viewer, size, offset));
        return new Page(content, total, (total + size - 1) / size, offset + size < total, page, size);
    }

    enum Gallery { CONTEST, STUDIO, EXHIBITION, OWN, MEMBER, LIKED, MARKET }

    List<ScreenResponse.Artwork> gallery(Gallery gallery, Object key, Long viewer, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(BAD_REQUEST);
        var rows = mapper.gallery(gallery.name(), key, viewer, size, (long) page * size);
        return assemble(rows).stream().map(ScreenResponse::artwork).toList();
    }

    private List<PostReader.Artwork> assemble(List<PostRow> rows) {
        // Load all photos for the page in one query, preserving each gallery's order.
        Map<Long, List<PostReader.Image>> photos = new LinkedHashMap<>();
        rows.forEach(row -> photos.put(row.id(), new ArrayList<>()));
        if (!rows.isEmpty()) {
            for (var photo : mapper.findPhotos(photos.keySet())) {
                photos.get(photo.targetId()).add(PostReader.image(photo));
            }
        }
        return rows.stream().map(row -> PostReader.artwork(row, photos.get(row.id()))).toList();
    }
}
