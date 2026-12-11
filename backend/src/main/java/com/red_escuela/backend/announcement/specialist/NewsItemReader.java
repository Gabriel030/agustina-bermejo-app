package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.NewsItem;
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

    public List<NewsItem> listAll() {
        return newsItemRepository.findAllByOrderByCreatedAtDescIdDesc();
    }

    public List<NewsItem> listPublished() {
        return newsItemRepository.findByStatusOrderByPublishedAtDescIdDesc(NewsItemStatus.PUBLISHED);
    }
}
