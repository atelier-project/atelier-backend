package com.atelier.common;

import java.util.List;
import java.util.function.Function;

/** 무한 스크롤 응답. nextCursor가 null이면 마지막. */
public record SliceResponse<T>(List<T> items, Long nextCursor) {

    /**
     * @param fetched limit + 1개까지 조회한 행
     */
    public static <R, T> SliceResponse<T> of(List<R> fetched, int limit,
                                             Function<R, Long> cursorOf, Function<R, T> mapper) {
        boolean hasNext = fetched.size() > limit;
        List<R> rows = hasNext ? fetched.subList(0, limit) : fetched;
        Long next = hasNext ? cursorOf.apply(rows.get(rows.size() - 1)) : null;
        return new SliceResponse<>(rows.stream().map(mapper).toList(), next);
    }
}
