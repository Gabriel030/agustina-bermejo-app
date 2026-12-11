package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.specialist.NewsItemRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class DeleteNewsItemService implements DeleteNewsItemUseCase {

    private final NewsItemRecorder newsItemRecorder;

    public DeleteNewsItemService(NewsItemRecorder newsItemRecorder) {
        this.newsItemRecorder = newsItemRecorder;
    }

    @Override
    public void delete(Long id) {
        newsItemRecorder.delete(id);
    }
}
