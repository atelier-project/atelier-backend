package com.atelier.notice;

import com.atelier.common.ApiException;
import com.atelier.common.PageResponse;
import com.atelier.common.Validators;
import com.atelier.common.ViewTracker;
import com.atelier.file.FileInfo;
import com.atelier.file.FileStorage;
import com.atelier.file.FileTarget;
import com.atelier.file.StoredFile;
import com.atelier.file.UploadFile;
import com.atelier.file.UploadFileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class NoticeService {

    private static final Set<Integer> PAGE_SIZES = Set.of(10, 20, 50);
    private static final int MAX_ATTACHMENTS = 5;
    private static final int MAX_PINS = 3;
    private static final int MAX_CONTENT_LENGTH = 60_000;
    private static final String ATTACHMENT = FileTarget.NOTICE_ATTACHMENT.name();
    private static final String IMAGE = FileTarget.NOTICE_IMAGE.name();
    private static final Pattern EDITOR_IMAGE = Pattern.compile("/api/files/(\\d+)");

    private final NoticeMapper noticeMapper;
    private final UploadFileMapper uploadFileMapper;
    private final FileStorage fileStorage;
    private final ViewTracker viewTracker;

    @Transactional
    public long create(long adminId, String title, String content, List<MultipartFile> files) {
        String validTitle = Validators.requiredText(title, "제목", 100).strip();
        String validContent = validContent(content);
        List<MultipartFile> attachments = nonEmpty(files);
        if (attachments.size() > MAX_ATTACHMENTS) {
            throw ApiException.badRequest("첨부파일은 최대 5개까지 올릴 수 있습니다");
        }

        NoticeRow notice = new NoticeRow();
        notice.setMemberId(adminId);
        notice.setTitle(validTitle);
        notice.setContent(validContent);
        noticeMapper.insert(notice);

        attachEditorImages(notice.getId(), adminId, validContent);
        List<String> storedPaths = new ArrayList<>();
        try {
            saveAttachments(adminId, notice.getId(), attachments, 0, storedPaths);
        } catch (RuntimeException e) {
            storedPaths.forEach(fileStorage::delete);
            throw e;
        }
        return notice.getId();
    }

    public PageResponse<NoticeListItem> list(int page, int size) {
        if (!PAGE_SIZES.contains(size)) {
            throw ApiException.badRequest("한 번에 볼 개수는 10 · 20 · 50개 중에서 선택해주세요");
        }
        int safePage = Math.max(page, 1);
        List<NoticeListItem> items = noticeMapper.selectList((safePage - 1) * size, size).stream()
                .map(NoticeListItem::from).toList();
        return PageResponse.of(items, safePage, size, noticeMapper.countAlive());
    }

    /** 같은 사람이 같은 날 다시 조회하면 조회수를 올리지 않는다. */
    @Transactional
    public NoticeDetail detail(long id, String viewerKey) {
        NoticeRow notice = getAlive(id);
        if (viewTracker.firstViewToday("notice", id, viewerKey)) {
            noticeMapper.increaseViewCount(id);
            notice.setViewCount(notice.getViewCount() + 1);
        }
        List<FileInfo> files = uploadFileMapper.findByTarget(ATTACHMENT, id).stream().map(FileInfo::from).toList();

        List<Long> ordered = noticeMapper.selectOrderedIds();
        int index = ordered.indexOf(id);
        NoticeLink prev = index > 0 ? link(ordered.get(index - 1)) : null;
        NoticeLink next = index >= 0 && index < ordered.size() - 1 ? link(ordered.get(index + 1)) : null;

        boolean modified = notice.getUpdatedAt().isAfter(notice.getCreatedAt());
        return new NoticeDetail(id, notice.getTitle(), notice.getContent(), notice.getCreatedAt(),
                modified ? notice.getUpdatedAt() : null, notice.getViewCount(), notice.getPinOrder() != null,
                files, prev, next);
    }

    /**
     * @param removeFileIds 삭제할 기존 첨부파일 id(하드 삭제). 없으면 기존 첨부 유지.
     */
    @Transactional
    public void update(long id, long adminId, String title, String content,
                       List<Long> removeFileIds, List<MultipartFile> newFiles) {
        getAlive(id);
        String validTitle = Validators.requiredText(title, "제목", 100).strip();
        String validContent = validContent(content);

        List<UploadFile> existing = uploadFileMapper.findByTarget(ATTACHMENT, id);
        Set<Long> removeIds = new HashSet<>(removeFileIds == null ? List.of() : removeFileIds);
        Set<Long> existingIds = new HashSet<>();
        existing.forEach(f -> existingIds.add(f.getId()));
        if (!existingIds.containsAll(removeIds)) {
            throw ApiException.badRequest("삭제할 첨부파일을 찾을 수 없습니다");
        }
        List<MultipartFile> attachments = nonEmpty(newFiles);
        int remaining = existing.size() - removeIds.size();
        if (remaining + attachments.size() > MAX_ATTACHMENTS) {
            throw ApiException.badRequest("첨부파일은 최대 5개까지 올릴 수 있습니다");
        }

        noticeMapper.update(id, validTitle, validContent);
        attachEditorImages(id, adminId, validContent);

        List<String> storedPaths = new ArrayList<>();
        try {
            saveAttachments(adminId, id, attachments, existing.size(), storedPaths);
        } catch (RuntimeException e) {
            storedPaths.forEach(fileStorage::delete);
            throw e;
        }
        for (UploadFile file : existing) {
            if (removeIds.contains(file.getId())) {
                uploadFileMapper.deleteById(file.getId());
                fileStorage.delete(file.getStoredPath());
            }
        }
    }

    /** 소프트 삭제. 고정 공지면 고정도 해제되고, 첨부파일 링크로는 더 이상 접근할 수 없다. */
    @Transactional
    public void delete(long id) {
        getAlive(id);
        noticeMapper.softDelete(id);
    }

    /** 고정 공지를 보낸 목록으로 교체한다. 목록에 없는 기존 고정은 해제, 빈 목록이면 전체 해제. */
    @Transactional
    public void pin(List<Long> noticeIds) {
        List<Long> ids = noticeIds == null ? List.of() : noticeIds;
        if (ids.size() > MAX_PINS) {
            throw ApiException.badRequest("고정 공지는 최대 3개까지 설정할 수 있습니다");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw ApiException.badRequest("같은 공지를 중복해서 고정할 수 없습니다");
        }
        if (!ids.isEmpty() && noticeMapper.countAliveByIds(ids) != ids.size()) {
            throw ApiException.badRequest("고정할 공지를 찾을 수 없습니다");
        }
        noticeMapper.clearPins();
        for (int i = 0; i < ids.size(); i++) {
            noticeMapper.setPin(ids.get(i), i + 1);
        }
    }

    /** 웹 에디터에 넣을 사진 업로드. 공지를 저장할 때 본문에 쓰인 사진이 공지에 연결된다. */
    @Transactional
    public FileInfo uploadEditorImage(long adminId, MultipartFile image) {
        StoredFile stored = fileStorage.store(image, FileStorage.IMAGE_EXT);
        UploadFile row = toRow(adminId, null, stored, null, IMAGE);
        uploadFileMapper.insert(row);
        return FileInfo.from(row);
    }

    private NoticeRow getAlive(long id) {
        NoticeRow notice = noticeMapper.findAlive(id);
        if (notice == null) {
            throw ApiException.invalidPage();
        }
        return notice;
    }

    private NoticeLink link(long id) {
        NoticeRow notice = noticeMapper.findAlive(id);
        return notice == null ? null : new NoticeLink(notice.getId(), notice.getTitle());
    }

    private void saveAttachments(long adminId, long noticeId, List<MultipartFile> files, int startOrder,
                                 List<String> storedPaths) {
        for (int i = 0; i < files.size(); i++) {
            StoredFile stored = fileStorage.store(files.get(i), FileStorage.ATTACHMENT_EXT);
            storedPaths.add(stored.storedPath());
            uploadFileMapper.insert(toRow(adminId, noticeId, stored, startOrder + i, ATTACHMENT));
        }
    }

    private void attachEditorImages(long noticeId, long adminId, String content) {
        Matcher matcher = EDITOR_IMAGE.matcher(content);
        Set<Long> ids = new HashSet<>();
        while (matcher.find()) {
            ids.add(Long.parseLong(matcher.group(1)));
        }
        if (!ids.isEmpty()) {
            uploadFileMapper.attachEditorImages(noticeId, adminId, new ArrayList<>(ids));
        }
    }

    private static UploadFile toRow(long memberId, Long targetId, StoredFile stored, Integer sortOrder,
                                    String targetType) {
        UploadFile row = new UploadFile();
        row.setMemberId(memberId);
        row.setTargetType(targetType);
        row.setTargetId(targetId);
        row.setOriginalName(stored.originalName());
        row.setStoredPath(stored.storedPath());
        row.setContentType(stored.contentType());
        row.setFileSize(stored.size());
        row.setSortOrder(sortOrder);
        return row;
    }

    private static String validContent(String content) {
        if (content == null || content.isBlank()) {
            throw ApiException.badRequest("내용을 입력해주세요");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw ApiException.badRequest("내용이 너무 깁니다");
        }
        return content;
    }

    private static List<MultipartFile> nonEmpty(List<MultipartFile> files) {
        return files == null ? List.of() : files.stream().filter(f -> !f.isEmpty()).toList();
    }
}
