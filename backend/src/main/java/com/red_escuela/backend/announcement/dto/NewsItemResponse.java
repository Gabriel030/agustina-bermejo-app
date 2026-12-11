package com.red_escuela.backend.announcement.dto;

import com.red_escuela.backend.announcement.entity.NewsItem;
import com.red_escuela.backend.announcement.entity.NewsItemStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record NewsItemResponse(
        Long id,
        String title,
        String body,
        @Schema(nullable = true) String linkUrl,
        NewsItemStatus status,
        @Schema(nullable = true) LocalDateTime publishedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static NewsItemResponse from(NewsItem item) {
        return new NewsItemResponse(item.getId(), item.getTitle(), item.getBody(), item.getLinkUrl(), item.getStatus(),
                item.getPublishedAt(), item.getCreatedAt(), item.getUpdatedAt());
    }
}
