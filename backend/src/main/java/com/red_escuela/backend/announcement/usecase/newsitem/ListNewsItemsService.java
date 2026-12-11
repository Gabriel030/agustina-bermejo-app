package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.specialist.NewsItemReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListNewsItemsService implements ListNewsItemsUseCase {

    private final NewsItemReader newsItemReader;

    public ListNewsItemsService(NewsItemReader newsItemReader) {
        this.newsItemReader = newsItemReader;
    }

    @Override
    public List<NewsItemResponse> list() {
        return newsItemReader.listAll().stream().map(NewsItemResponse::from).toList();
    }
}
