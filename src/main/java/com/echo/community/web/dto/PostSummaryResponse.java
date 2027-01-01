package com.echo.community.web.dto;

import java.time.LocalDateTime;

public record PostSummaryResponse(
        Long id,
        Long authorId,
        String authorName,
        String title,
        LocalDateTime createdAt,
        Integer likeCount,
        Integer commentCount,
        Integer viewCount,
        Double hotScore
) {
}
