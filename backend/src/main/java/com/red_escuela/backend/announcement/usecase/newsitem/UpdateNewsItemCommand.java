package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.SaveNewsItemRequest;

public record UpdateNewsItemCommand(Long id, SaveNewsItemRequest request) {
}
