package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.dto.SaveNewsItemRequest;
import com.red_escuela.backend.announcement.specialist.NewsItemRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateNewsItemService implements CreateNewsItemUseCase {

    private final NewsItemRecorder newsItemRecorder;

    public CreateNewsItemService(NewsItemRecorder newsItemRecorder) {
        this.newsItemRecorder = newsItemRecorder;
    }

    @Override
    public NewsItemResponse create(SaveNewsItemRequest request) {
        return NewsItemResponse.from(newsItemRecorder.create(request.title(), request.body(), request.linkUrl(), request.visibleFrom(),
                request.visibleUntil(), request.audience()));
    }
}
