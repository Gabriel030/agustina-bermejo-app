package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.dto.ReorderNewsItemsRequest;

import java.util.List;

public interface ReorderNewsItemsUseCase {

    List<NewsItemResponse> reorder(ReorderNewsItemsRequest request);
}
