package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.specialist.NewsItemRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateNewsItemService implements UpdateNewsItemUseCase {

    private final NewsItemRecorder newsItemRecorder;

    public UpdateNewsItemService(NewsItemRecorder newsItemRecorder) {
        this.newsItemRecorder = newsItemRecorder;
    }

    @Override
    public NewsItemResponse update(UpdateNewsItemCommand command) {
        return NewsItemResponse.from(newsItemRecorder.update(command.id(), command.request().title(), command.request().body(),
                command.request().linkUrl(), command.request().visibleFrom(), command.request().visibleUntil(), command.request().audience()));
    }
}
