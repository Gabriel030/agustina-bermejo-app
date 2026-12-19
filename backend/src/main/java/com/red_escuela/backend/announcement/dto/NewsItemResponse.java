package com.red_escuela.backend.announcement.dto;

import com.red_escuela.backend.announcement.entity.NewsItem;
import com.red_escuela.backend.announcement.entity.NewsItemStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record NewsItemResponse(
        Long id,
        String title,
        String body,
        @Schema(nullable = true) String linkUrl,
        NewsItemStatus status,
        @Schema(nullable = true) LocalDateTime publishedAt,
        int displayOrder,
        @Schema(nullable = true) LocalDate visibleFrom,
        @Schema(nullable = true) LocalDate visibleUntil,
        List<String> audience,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static NewsItemResponse from(NewsItem item) {
        return new NewsItemResponse(item.getId(), item.getTitle(), item.getBody(), item.getLinkUrl(), item.getStatus(),
                item.getPublishedAt(), item.getDisplayOrder(), item.getVisibleFrom(),
                item.getVisibleUntil(), item.getAudience().stream().sorted().toList(), item.getCreatedAt(), item.getUpdatedAt());
    }
}
