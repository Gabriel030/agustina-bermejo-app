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
        return newsItemRecorder.update(command.id(), command.request());
    }
}
