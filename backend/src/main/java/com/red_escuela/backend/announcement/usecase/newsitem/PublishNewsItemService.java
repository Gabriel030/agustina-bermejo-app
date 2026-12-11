package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.specialist.NewsItemRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PublishNewsItemService implements PublishNewsItemUseCase {

    private final NewsItemRecorder newsItemRecorder;

    public PublishNewsItemService(NewsItemRecorder newsItemRecorder) {
        this.newsItemRecorder = newsItemRecorder;
    }

    @Override
    public NewsItemResponse publish(Long id) {
        return NewsItemResponse.from(newsItemRecorder.publish(id));
    }
}
