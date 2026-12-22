package com.atelier.community;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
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
    public enum Kind { GENERAL_POST_IMAGE, NOTICE_IMAGE, NOTICE_ATTACHMENT }
    public record Uploaded(long id, String name) {}
    private final Path root;
    private final JdbcClient db;

    public UploadStore(@Value("${atelier.upload-dir:${user.home}/.atelier/uploads}") Path root, JdbcClient db) {
        this.root = root.toAbsolutePath().normalize();
        this.db = db;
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
        var key = new GeneratedKeyHolder();
        var now = PostService.now();
        db.sql("""
                insert into upload_file(member_id,target_type,original_name,stored_path,content_type,
                                        file_size,created_at,updated_at) values(?,?,?,?,?,?,?,?)
                """).params(member, kind.name(), name, stored, type, bytes.length, now, now).update(key);
        return new Uploaded(key.getKey().longValue(), name);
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

    public void link(long member, Kind kind, long target, List<Long> ids) {
        if (ids.stream().anyMatch(Objects::isNull)
                || new HashSet<>(ids).size() != ids.size()) throw new ResponseStatusException(BAD_REQUEST);
        var old = db.sql("""
                select id, stored_path as path from upload_file where target_type=? and target_id=? for update
                """).params(kind.name(), target).query(Stored.class).list();
        for (int i = 0; i < ids.size(); i++) {
            int count = db.sql("""
                    update upload_file set target_id=?, sort_order=?, updated_at=?
                    where id=? and target_type=? and ((target_id is null and member_id=?) or target_id=?)
                    """).params(target, i, PostService.now(), ids.get(i), kind.name(), member, target).update();
            if (count != 1) throw new ResponseStatusException(BAD_REQUEST);
        }
        for (var file : old) {
            if (!ids.contains(file.id())) remove(file);
        }
    }

    void removeLinked(List<String> types, List<Long> ids) {
        db.sql("""
                select id, stored_path as path from upload_file
                where target_type in (:types) and target_id in (:ids) for update
                """).param("types", types).param("ids", ids).query(Stored.class).list().forEach(this::remove);
    }

    private void remove(Stored file) {
        db.sql("delete from upload_file where id=?").param(file.id()).update();
        deleteOnCompletion(resolve(file.path()), true);
    }

    @Scheduled(cron = "0 15 3 * * *", zone = "Asia/Seoul")
    public void cleanUnused() {
        var cutoff = PostService.now().minusDays(1);
        db.sql("select id, stored_path as path from upload_file where target_id is null and created_at < ? for update")
                .param(cutoff).query(Stored.class).list().forEach(this::remove);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Resource> download(long target, long fileId, boolean notice) {
        String filter = notice ? """
                f.target_type in ('NOTICE_IMAGE','NOTICE_ATTACHMENT') and exists
                (select 1 from notice n where n.id=f.target_id and n.deleted_at is null)
                """ : """
                f.target_type='GENERAL_POST_IMAGE' and exists
                (select 1 from general_post p join member m on m.id=p.member_id
                 where p.id=f.target_id and p.deleted_at is null and m.deleted_at is null)
                """;
        return db.sql("select * from upload_file f where f.target_id=? and f.id=? and " + filter)
                .params(target, fileId).query((rs, row) -> {
                    Path path = resolve(rs.getString("stored_path"));
                    if (!Files.isRegularFile(path)) throw new ResponseStatusException(NOT_FOUND);
                    boolean attachment = rs.getString("target_type").equals("NOTICE_ATTACHMENT");
                    var disposition = attachment ? ContentDisposition.attachment() : ContentDisposition.inline();
                    return ResponseEntity.ok().header("X-Content-Type-Options", "nosniff")
                            .cacheControl(CacheControl.noStore())
                            .header(HttpHeaders.CONTENT_DISPOSITION,
                                    disposition.filename(rs.getString("original_name"), UTF_8).build().toString())
                            .contentType(attachment ? MediaType.APPLICATION_OCTET_STREAM
                                    : MediaType.parseMediaType(rs.getString("content_type")))
                            .body((Resource) new FileSystemResource(path));
                }).optional().orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }
}
