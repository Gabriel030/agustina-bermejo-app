package com.red_escuela.backend.announcement.dto;

import com.red_escuela.backend.announcement.entity.NewsItem;
import io.swagger.v3.oas.annotations.media.Schema;

public record MyNewsItemResponse(Long id, String title, String body, @Schema(nullable = true) String linkUrl) {

    public static MyNewsItemResponse from(NewsItem item) {
        return new MyNewsItemResponse(item.getId(), item.getTitle(), item.getBody(), item.getLinkUrl());
    }
}
