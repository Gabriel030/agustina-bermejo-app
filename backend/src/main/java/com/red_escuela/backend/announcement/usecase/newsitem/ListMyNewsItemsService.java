package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.MyNewsItemResponse;
import com.red_escuela.backend.announcement.specialist.NewsItemReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.permission.AuthenticatedRoles;

import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

@UseCase
public class ListMyNewsItemsService implements ListMyNewsItemsUseCase {

    private final NewsItemReader newsItemReader;

    public ListMyNewsItemsService(NewsItemReader newsItemReader) {
        this.newsItemReader = newsItemReader;
    }

    @Override
    public List<MyNewsItemResponse> listForMe() {
        List<String> roles = AuthenticatedRoles.namesOf(SecurityContextHolder.getContext().getAuthentication());
        return newsItemReader.listVisibleTo(roles).stream().map(MyNewsItemResponse::from).toList();
    }
}
