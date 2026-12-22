package com.atelier.community;

import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

@RequiredArgsConstructor
class NewUpload {
    Long id;
    final long memberId;
    final String targetType;
    final String originalName;
    final String storedPath;
    final String contentType;
    final long fileSize;
    final LocalDateTime now;
}
