package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;

import java.util.List;

public interface ListNewsItemsUseCase {

    List<NewsItemResponse> list();
}
