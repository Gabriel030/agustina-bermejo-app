package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.dto.SaveNewsItemRequest;

public interface CreateNewsItemUseCase {

    NewsItemResponse create(SaveNewsItemRequest request);
}
