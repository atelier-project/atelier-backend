package com.atelier.community;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
@Slf4j
public class UploadStore {
    public enum Kind { GENERAL_POST_IMAGE, MARKET_IMAGE, NOTICE_IMAGE, NOTICE_ATTACHMENT }
    public record Uploaded(long id, String name) {}
    private final Path root;
    private final UploadMapper mapper;

    public UploadStore(@Value("${atelier.upload-dir:${user.home}/.atelier/uploads}") Path root, UploadMapper mapper) {
        this.root = root.toAbsolutePath().normalize();
        this.mapper = mapper;
    }

    private Path resolve(String name) {
        Path path = root.resolve(name).normalize();
        if (!root.equals(path.getParent()) || Files.isSymbolicLink(path)) throw new ResponseStatusException(NOT_FOUND);
        return path;
    }

    @Transactional(rollbackFor = IOException.class)
    public Uploaded upload(long member, Kind kind, MultipartFile file) throws IOException {
        String name = file.getOriginalFilename();
        if (name == null || name.isBlank() || name.length() > 255 || name.contains("/") || name.contains("\\")
                || name.chars().anyMatch(Character::isISOControl) || file.isEmpty() || file.getSize() > 10485760) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        byte[] bytes = file.getBytes();
        String type = UploadFormat.detect(name, bytes, kind == Kind.NOTICE_ATTACHMENT);
        String stored = UUID.randomUUID().toString();
        Files.createDirectories(root);
        Path path = resolve(stored);
        Files.createFile(path);
        deleteOnCompletion(path, false);
        Files.write(path, bytes);
        var upload = new NewUpload(member, kind.name(), name, stored, type, bytes.length, PostService.now());
        mapper.insert(upload);
        return new Uploaded(upload.id, name);
    }
    private void deleteOnCompletion(Path path, boolean onCommit) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if ((status == STATUS_COMMITTED) == onCommit) {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException e) {
                        log.warn("Could not remove stored file {}", path.getFileName(), e);
                    }
                }
            }
        });
    }

    record Stored(long id, String path) {}
    record Download(String storedPath, String targetType, String originalName, String contentType) {}

    public void link(long member, Kind kind, long target, List<Long> ids) {
        if (ids.stream().anyMatch(Objects::isNull)
                || new HashSet<>(ids).size() != ids.size()) throw new ResponseStatusException(BAD_REQUEST);
        var old = mapper.findLinkedForUpdate(kind.name(), target);
        for (int i = 0; i < ids.size(); i++) {
            int count = mapper.link(target, i, PostService.now(), ids.get(i), kind.name(), member);
            if (count != 1) throw new ResponseStatusException(BAD_REQUEST);
        }
        for (var file : old) {
            if (!ids.contains(file.id())) remove(file);
        }
    }

    void removeLinked(List<String> types, List<Long> ids) {
        mapper.findByTargetsForUpdate(types, ids).forEach(this::remove);
    }

    private void remove(Stored file) {
        mapper.delete(file.id());
        deleteOnCompletion(resolve(file.path()), true);
    }

    @Scheduled(cron = "0 15 3 * * *", zone = "Asia/Seoul")
    public void cleanUnused() {
        mapper.findUnusedForUpdate(PostService.now().minusDays(1)).forEach(this::remove);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Resource> download(long target, long fileId, boolean notice) {
        return serve(mapper.findDownload(target, fileId, notice));
    }

    ResponseEntity<Resource> marketDownload(long target, long fileId) {
        return serve(mapper.findMarketDownload(target, fileId));
    }

    private ResponseEntity<Resource> serve(Download file) {
        if (file == null) throw new ResponseStatusException(NOT_FOUND);
        Path path = resolve(file.storedPath());
        if (!Files.isRegularFile(path)) throw new ResponseStatusException(NOT_FOUND);
        boolean attachment = file.targetType().equals("NOTICE_ATTACHMENT");
        var disposition = attachment ? ContentDisposition.attachment() : ContentDisposition.inline();
        return ResponseEntity.ok().header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        disposition.filename(file.originalName(), UTF_8).build().toString())
                .contentType(attachment ? MediaType.APPLICATION_OCTET_STREAM
                        : MediaType.parseMediaType(file.contentType()))
                .body((Resource) new FileSystemResource(path));
    }
}
