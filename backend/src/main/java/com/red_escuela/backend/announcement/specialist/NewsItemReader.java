package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.dto.MyNewsItemResponse;
import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.entity.NewsItemStatus;
import com.red_escuela.backend.announcement.repository.NewsItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class NewsItemReader {

    private final NewsItemRepository newsItemRepository;

    public NewsItemReader(NewsItemRepository newsItemRepository) {
        this.newsItemRepository = newsItemRepository;
    }

    public List<NewsItemResponse> listAll() {
        return newsItemRepository.findAllByOrderByCreatedAtDescIdDesc().stream().map(NewsItemResponse::from).toList();
    }

    public List<MyNewsItemResponse> listPublished() {
        return newsItemRepository.findByStatusOrderByPublishedAtDescIdDesc(NewsItemStatus.PUBLISHED).stream()
                .map(MyNewsItemResponse::from).toList();
    }
}
