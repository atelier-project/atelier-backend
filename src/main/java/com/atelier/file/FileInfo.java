package com.atelier.file;

public record FileInfo(long id, String name, long size, String url) {

    public static String urlOf(long id) {
        return "/api/files/" + id;
    }

    public static FileInfo from(UploadFile f) {
        return new FileInfo(f.getId(), f.getOriginalName(), f.getFileSize(), urlOf(f.getId()));
    }
}
