package com.atelier.post;

import com.atelier.common.ApiException;
import com.atelier.common.LoginMember;
import com.atelier.common.SliceResponse;
import com.atelier.common.ViewTracker;
import com.atelier.common.Validators;
import com.atelier.file.FileInfo;
import com.atelier.file.FileStorage;
import com.atelier.file.FileTarget;
import com.atelier.file.StoredFile;
import com.atelier.file.UploadFile;
import com.atelier.file.UploadFileMapper;
import com.atelier.member.Member;
import com.atelier.member.MemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PostService {

    public static final int PAGE_SIZE = 24;
    private static final int MAX_IMAGES = 10;
    private static final String TARGET = FileTarget.GENERAL_POST.name();

    private final PostMapper postMapper;
    private final UploadFileMapper uploadFileMapper;
    private final MemberMapper memberMapper;
    private final FileStorage fileStorage;
    private final ViewTracker viewTracker;

    @Transactional
    public long create(long memberId, String title, String content, List<MultipartFile> images) {
        String validTitle = Validators.requiredText(title, "제목", 100).strip();
        String validContent = Validators.optionalText(content, "내용", 2000);
        List<MultipartFile> files = nonEmpty(images);
        if (files.isEmpty() || files.size() > MAX_IMAGES) {
            throw ApiException.badRequest("사진은 1~10장 올려주세요");
        }

        PostRow post = new PostRow();
        post.setMemberId(memberId);
        post.setTitle(validTitle);
        post.setContent(validContent);
        postMapper.insert(post);

        List<String> storedPaths = new ArrayList<>();
        try {
            saveImages(memberId, post.getId(), files, 0, storedPaths);
        } catch (RuntimeException e) {
            storedPaths.forEach(fileStorage::delete);
            throw e;
        }
        return post.getId();
    }

    public SliceResponse<PostListItem> list(Long cursor, LoginMember viewer) {
        List<PostRow> rows = postMapper.selectList(cursor, PAGE_SIZE + 1, viewerId(viewer));
        return SliceResponse.of(rows, PAGE_SIZE, PostRow::getCursorId, PostListItem::from);
    }

    public SliceResponse<PostListItem> listByMember(String nickname, Long cursor, LoginMember viewer) {
        Member member = memberMapper.findAliveByNickname(nickname);
        if (member == null) {
            throw ApiException.invalidPage();
        }
        List<PostRow> rows = postMapper.selectByMember(member.getId(), cursor, PAGE_SIZE + 1, viewerId(viewer));
        return SliceResponse.of(rows, PAGE_SIZE, PostRow::getCursorId, PostListItem::from);
    }

    public SliceResponse<PostListItem> listLiked(long memberId, Long cursor) {
        List<PostRow> rows = postMapper.selectLikedBy(memberId, cursor, PAGE_SIZE + 1);
        return SliceResponse.of(rows, PAGE_SIZE, PostRow::getCursorId, PostListItem::from);
    }

    /** 같은 사람이 같은 날 다시 조회하면 조회수를 올리지 않는다. */
    @Transactional
    public PostDetail detail(long id, LoginMember viewer, String viewerKey) {
        PostRow post = getAlive(id, viewer);
        if (viewTracker.firstViewToday("post", id, viewerKey)) {
            postMapper.increaseViewCount(id);
            post.setViewCount(post.getViewCount() + 1);
        }
        List<FileInfo> images = uploadFileMapper.findByTarget(TARGET, id).stream().map(FileInfo::from).toList();
        return PostDetail.of(post, images, viewerId(viewer));
    }

    /**
     * @param removeImageIds 지울 기존 사진 id(없으면 기존 사진 유지). 새 사진은 남은 사진 뒤에 붙는다.
     */
    @Transactional
    public void update(long id, long memberId, String title, String content,
                       List<Long> removeImageIds, List<MultipartFile> newImages) {
        PostRow post = getAlive(id, null);
        if (post.getMemberId() != memberId) {
            throw ApiException.forbidden("작성자만 수정할 수 있습니다");
        }
        String validTitle = Validators.requiredText(title, "제목", 100).strip();
        String validContent = Validators.optionalText(content, "내용", 2000);

        List<UploadFile> existing = uploadFileMapper.findByTarget(TARGET, id);
        Set<Long> removeIds = new HashSet<>(removeImageIds == null ? List.of() : removeImageIds);
        Set<Long> existingIds = new HashSet<>();
        existing.forEach(f -> existingIds.add(f.getId()));
        if (!existingIds.containsAll(removeIds)) {
            throw ApiException.badRequest("삭제할 사진을 찾을 수 없습니다");
        }
        List<UploadFile> remaining = existing.stream().filter(f -> !removeIds.contains(f.getId())).toList();
        List<MultipartFile> files = nonEmpty(newImages);
        int total = remaining.size() + files.size();
        if (total < 1 || total > MAX_IMAGES) {
            throw ApiException.badRequest("사진은 1~10장 올려주세요");
        }

        postMapper.update(id, validTitle, validContent);

        List<String> storedPaths = new ArrayList<>();
        try {
            saveImages(memberId, id, files, remaining.size(), storedPaths);
        } catch (RuntimeException e) {
            storedPaths.forEach(fileStorage::delete);
            throw e;
        }
        for (int i = 0; i < remaining.size(); i++) {
            uploadFileMapper.updateSortOrder(remaining.get(i).getId(), i);
        }
        for (UploadFile removed : existing) {
            if (removeIds.contains(removed.getId())) {
                uploadFileMapper.deleteById(removed.getId());
                fileStorage.delete(removed.getStoredPath());
            }
        }
    }

    /** 작성자 본인 또는 관리자만 삭제할 수 있다(소프트 삭제). */
    @Transactional
    public void delete(long id, LoginMember requester) {
        PostRow post = getAlive(id, null);
        if (post.getMemberId() != requester.id() && !requester.isAdmin()) {
            throw ApiException.forbidden("작성자 또는 관리자만 삭제할 수 있습니다");
        }
        postMapper.softDelete(id);
    }

    @Transactional
    public void like(long id, long memberId) {
        requireAlive(id);
        postMapper.insertLike(id, memberId);
    }

    @Transactional
    public void unlike(long id, long memberId) {
        requireAlive(id);
        postMapper.deleteLike(id, memberId);
    }

    private PostRow getAlive(long id, LoginMember viewer) {
        PostRow post = postMapper.findDetail(id, viewerId(viewer));
        if (post == null) {
            throw ApiException.invalidPage();
        }
        return post;
    }

    private void requireAlive(long id) {
        if (postMapper.countAlive(id) == 0) {
            throw ApiException.invalidPage();
        }
    }

    private void saveImages(long memberId, long postId, List<MultipartFile> files, int startOrder,
                            List<String> storedPaths) {
        for (int i = 0; i < files.size(); i++) {
            StoredFile stored = fileStorage.store(files.get(i), FileStorage.IMAGE_EXT);
            storedPaths.add(stored.storedPath());
            UploadFile row = new UploadFile();
            row.setMemberId(memberId);
            row.setTargetType(TARGET);
            row.setTargetId(postId);
            row.setOriginalName(stored.originalName());
            row.setStoredPath(stored.storedPath());
            row.setContentType(stored.contentType());
            row.setFileSize(stored.size());
            row.setSortOrder(startOrder + i);
            uploadFileMapper.insert(row);
        }
    }

    private static List<MultipartFile> nonEmpty(List<MultipartFile> files) {
        return files == null ? List.of() : files.stream().filter(f -> !f.isEmpty()).toList();
    }

    private static Long viewerId(LoginMember viewer) {
        return viewer == null ? null : viewer.id();
    }
}
