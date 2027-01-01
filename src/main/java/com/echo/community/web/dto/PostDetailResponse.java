package com.echo.community.web.dto;

import java.time.LocalDateTime;

public record PostDetailResponse(
        Long id,
        Long authorId,
        String authorName,
        String title,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Integer likeCount,
        Integer commentCount,
        Integer viewCount
) {
}
