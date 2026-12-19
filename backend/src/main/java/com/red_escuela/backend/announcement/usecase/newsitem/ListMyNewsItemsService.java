package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.MyNewsItemResponse;
import com.red_escuela.backend.announcement.specialist.NewsItemReader;
import com.red_escuela.backend.shared.UseCase;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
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
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        List<String> roles = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_")).map(authority -> authority.substring(5)).toList();
        return newsItemReader.listVisibleTo(roles).stream().map(MyNewsItemResponse::from).toList();
    }
}
