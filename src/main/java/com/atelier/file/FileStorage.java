package com.atelier.file;

import com.atelier.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 업로드 파일을 서버 폴더(atelier.upload-dir)에 저장한다. */
@Component
public class FileStorage {

    public static final Set<String> IMAGE_EXT = Set.of("jpg", "jpeg", "png", "gif", "webp");
    public static final Set<String> ATTACHMENT_EXT = Set.of("pdf", "jpg", "png", "docx", "xlsx", "pptx", "hwp");
    public static final long MAX_SIZE = 10L * 1024 * 1024;

    private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("png", "image/png"),
            Map.entry("gif", "image/gif"),
            Map.entry("webp", "image/webp"),
            Map.entry("pdf", "application/pdf"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("hwp", "application/x-hwp"));

    private static final DateTimeFormatter DIR_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM");

    private final Path root;

    public FileStorage(@Value("${atelier.upload-dir:${user.home}/.atelier/uploads}") String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public StoredFile store(MultipartFile file, Set<String> allowedExt) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("빈 파일은 업로드할 수 없습니다");
        }
        if (file.getSize() > MAX_SIZE) {
            throw ApiException.badRequest("파일은 10MB 이하만 업로드할 수 있습니다");
        }
        String originalName = cleanName(file.getOriginalFilename());
        String ext = extensionOf(originalName);
        if (!allowedExt.contains(ext)) {
            throw ApiException.badRequest("허용하지 않는 파일 형식입니다");
        }
        String relative = LocalDate.now().format(DIR_FORMAT) + "/" + UUID.randomUUID() + "." + ext;
        Path target = root.resolve(relative).normalize();
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException e) {
            throw new UncheckedIOException("파일 저장에 실패했습니다", e);
        }
        return new StoredFile(relative, originalName, CONTENT_TYPES.get(ext), file.getSize());
    }

    public Resource load(String storedPath) {
        Path path = root.resolve(storedPath).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) {
            return null;
        }
        return new FileSystemResource(path);
    }

    public void delete(String storedPath) {
        if (storedPath == null) {
            return;
        }
        Path path = root.resolve(storedPath).normalize();
        if (!path.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // 파일이 남아도 서비스에는 영향이 없으므로 무시한다.
        }
    }

    public static String contentTypeOfPath(String storedPath) {
        return CONTENT_TYPES.getOrDefault(extensionOf(storedPath), "application/octet-stream");
    }

    private static String cleanName(String name) {
        if (name == null || name.isBlank()) {
            throw ApiException.badRequest("파일 이름이 올바르지 않습니다");
        }
        String base = name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
        if (base.isEmpty()) {
            throw ApiException.badRequest("파일 이름이 올바르지 않습니다");
        }
        if (base.length() > 255) {
            String ext = extensionOf(base);
            base = base.substring(0, 255 - ext.length() - 1) + "." + ext;
        }
        return base;
    }

    private static String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
