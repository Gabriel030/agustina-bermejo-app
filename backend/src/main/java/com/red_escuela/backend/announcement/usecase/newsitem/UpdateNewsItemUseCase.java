package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;

public interface UpdateNewsItemUseCase {

    NewsItemResponse update(UpdateNewsItemCommand command);
}
