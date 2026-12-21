package com.atelier.file;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class UploadFile {
    private Long id;
    private Long memberId;
    private String targetType;
    private Long targetId;
    private String originalName;
    private String storedPath;
    private String contentType;
    private Long fileSize;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
