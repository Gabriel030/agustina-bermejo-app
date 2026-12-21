package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.dto.ReorderNewsItemsRequest;
import com.red_escuela.backend.announcement.specialist.NewsItemRecorder;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ReorderNewsItemsService implements ReorderNewsItemsUseCase {

    private final NewsItemRecorder newsItemRecorder;

    public ReorderNewsItemsService(NewsItemRecorder newsItemRecorder) {
        this.newsItemRecorder = newsItemRecorder;
    }

    @Override
    public List<NewsItemResponse> reorder(ReorderNewsItemsRequest request) {
        return newsItemRecorder.reorder(request.ids()).stream().map(NewsItemResponse::from).toList();
    }
}
