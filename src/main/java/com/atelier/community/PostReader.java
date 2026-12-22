package com.atelier.community;

import static org.springframework.http.HttpStatus.NOT_FOUND;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class PostReader {
    private final CommunityAccess access;
    private final PostMapper mapper;

    record Image(long id, String name, String url) {}
    record Artwork(long id, String title, String description, String genre, long authorId, String nickname,
                   String profileImagePath, LocalDateTime createdAt, LocalDateTime updatedAt,
                   int views, long likes, boolean liked, long comments, List<Image> images) {
        Artwork withView() {
            return new Artwork(id, title, description, genre, authorId, nickname, profileImagePath, createdAt,
                    updatedAt, views + 1, likes, liked, comments, images);
        }
    }

    Artwork detail(long id, Long viewer) {
        return describe(access.visiblePost(id), viewer);
    }

    Artwork describe(GeneralPost post, Long viewer) {
        var row = mapper.findRow(post.id, viewer);
        if (row == null) throw new ResponseStatusException(NOT_FOUND);
        return artwork(row, mapper.findPhotos(List.of(post.id)).stream().map(PostReader::image).toList());
    }

    static Image image(PhotoRow photo) {
        return new Image(photo.id(), photo.originalName(), "/posts/" + photo.targetId() + "/images/" + photo.id());
    }

    static Artwork artwork(PostRow row, List<Image> images) {
        return new Artwork(row.id(), row.title(), row.content(), row.genre(), row.memberId(), row.nickname(),
                row.profileImagePath(), row.createdAt(), row.updatedAt(), row.viewCount(), row.likes(),
                row.liked(), row.comments(), images);
    }
}
