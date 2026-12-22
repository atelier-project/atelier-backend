package com.atelier.community;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.List;

final class ScreenResponse {
    private ScreenResponse() {}

    record Author(String id, String name, String avatarUrl) {}
    record Artwork(String id, String authorId, Author author, String title, String description, String genre,
                   String type, int price, List<String> images, List<String> imageIds, int views,
                   long likes, boolean liked, long comments, LocalDateTime createdAt, LocalDateTime updatedAt) {}
    record Comment(String id, String authorId, Author author, String text, long likes, boolean liked,
                   LocalDateTime createdAt, LocalDateTime updatedAt) {}
    record Page(List<Artwork> content, long totalElements, long totalPages, boolean hasNext, int page, int size) {}

    static String url(String path) {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path(path).build().toUriString();
    }

    /** 저장 경로는 노출하지 않고 프로필 사진 API 주소로 바꾼다. */
    static String avatar(String memberId, String path) {
        return path == null ? null : url("/members/" + memberId + "/profile-image");
    }
    static Artwork artwork(PostReader.Artwork post) {
        String author = Long.toString(post.authorId());
        return new Artwork(Long.toString(post.id()), author, new Author(author, post.nickname(), avatar(author, post.profileImagePath())),
                post.title(), post.description() == null ? "" : post.description(), post.genre(), "community", 0,
                post.images().stream().map(image -> url(image.url())).toList(),
                post.images().stream().map(image -> Long.toString(image.id())).toList(),
                post.views(), post.likes(), post.liked(), post.comments(), post.createdAt(),
                post.createdAt().equals(post.updatedAt()) ? null : post.updatedAt());
    }

    static Comment comment(CommentService.Reply reply) {
        String author = Long.toString(reply.authorId());
        return new Comment(Long.toString(reply.id()), author, new Author(author, reply.nickname(), avatar(author, reply.profileImagePath())),
                reply.content(), reply.likes(), reply.liked(), reply.createdAt(),
                reply.createdAt().equals(reply.updatedAt()) ? null : reply.updatedAt());
    }

    static Page page(PostSearch.Page result) {
        return new Page(result.content().stream().map(ScreenResponse::artwork).toList(), result.totalElements(),
                result.totalPages(), result.hasNext(), result.page(), result.size());
    }
}
