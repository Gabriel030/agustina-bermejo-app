package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;

public interface PublishNewsItemUseCase {

    NewsItemResponse publish(Long id);
}
