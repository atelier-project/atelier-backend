package com.atelier.comment;

import com.atelier.common.ApiException;
import com.atelier.common.LoginMember;
import com.atelier.common.SliceResponse;
import com.atelier.post.PostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {

    private static final int PAGE_SIZE = 20;

    private final CommentMapper commentMapper;
    private final PostMapper postMapper;

    @Transactional
    public long create(long postId, long memberId, String content) {
        if (postMapper.countAlive(postId) == 0) {
            throw ApiException.invalidPage();
        }
        CommentRow comment = new CommentRow();
        comment.setPostId(postId);
        comment.setMemberId(memberId);
        comment.setContent(validContent(content));
        commentMapper.insert(comment);
        return comment.getId();
    }

    /** 최신순(기본) 또는 추천순(좋아요 많은 순, 같으면 최신순). 더보기로 20개씩. */
    public CommentPage list(long postId, boolean popular, int page, LoginMember viewer) {
        if (postMapper.countAlive(postId) == 0) {
            throw ApiException.invalidPage();
        }
        int safePage = Math.max(page, 0);
        Long viewerId = viewer == null ? null : viewer.id();
        List<CommentRow> rows = commentMapper.selectByPost(postId, popular, safePage * PAGE_SIZE,
                PAGE_SIZE + 1, viewerId);
        boolean hasNext = rows.size() > PAGE_SIZE;
        List<CommentItem> items = rows.stream().limit(PAGE_SIZE).map(r -> CommentItem.of(r, viewerId)).toList();
        return new CommentPage(items, safePage, hasNext);
    }

    public SliceResponse<MyCommentItem> listMine(long memberId, Long cursor) {
        List<CommentRow> rows = commentMapper.selectByMember(memberId, cursor, PAGE_SIZE + 1);
        return SliceResponse.of(rows, PAGE_SIZE, CommentRow::getId, MyCommentItem::from);
    }

    @Transactional
    public void update(long id, long memberId, String content) {
        CommentRow comment = getAlive(id);
        if (comment.getMemberId() != memberId) {
            throw ApiException.forbidden("작성자만 수정할 수 있습니다");
        }
        commentMapper.update(id, validContent(content));
    }

    /** 작성자 본인 또는 관리자만 삭제할 수 있다(소프트 삭제). */
    @Transactional
    public void delete(long id, LoginMember requester) {
        CommentRow comment = getAlive(id);
        if (comment.getMemberId() != requester.id() && !requester.isAdmin()) {
            throw ApiException.forbidden("작성자 또는 관리자만 삭제할 수 있습니다");
        }
        commentMapper.softDelete(id);
    }

    @Transactional
    public void like(long id, long memberId) {
        getAlive(id);
        commentMapper.insertLike(id, memberId);
    }

    @Transactional
    public void unlike(long id, long memberId) {
        getAlive(id);
        commentMapper.deleteLike(id, memberId);
    }

    private CommentRow getAlive(long id) {
        CommentRow comment = commentMapper.findAlive(id);
        if (comment == null) {
            throw ApiException.invalidPage();
        }
        return comment;
    }

    private static String validContent(String content) {
        if (content == null || content.isBlank()) {
            throw ApiException.badRequest("댓글 내용을 입력해주세요");
        }
        if (content.length() > 1000) {
            throw ApiException.badRequest("댓글은 최대 1,000자까지 입력할 수 있습니다");
        }
        return content;
    }
}
