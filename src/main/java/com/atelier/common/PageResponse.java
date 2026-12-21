package com.atelier.common;

import java.util.List;

/** 페이지 번호 방식 응답(page는 1부터). */
public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> of(List<T> items, int page, int size, long totalElements) {
        int totalPages = (int) Math.ceil(totalElements / (double) size);
        return new PageResponse<>(items, page, size, totalElements, totalPages);
    }
}
