package com.atelier.file;

public record StoredFile(String storedPath, String originalName, String contentType, long size) {
}
