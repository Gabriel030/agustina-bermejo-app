package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.MyNewsItemResponse;
import com.red_escuela.backend.announcement.specialist.NewsItemReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListMyNewsItemsService implements ListMyNewsItemsUseCase {

    private final NewsItemReader newsItemReader;

    public ListMyNewsItemsService(NewsItemReader newsItemReader) {
        this.newsItemReader = newsItemReader;
    }

    @Override
    public List<MyNewsItemResponse> listForMe() {
        return newsItemReader.listPublished().stream().map(MyNewsItemResponse::from).toList();
    }
}
