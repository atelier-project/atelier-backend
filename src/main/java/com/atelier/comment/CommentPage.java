package com.atelier.comment;

import java.util.List;

/** 더보기 방식 댓글 목록. page는 0부터. */
public record CommentPage(List<CommentItem> items, int page, boolean hasNext) {
}
