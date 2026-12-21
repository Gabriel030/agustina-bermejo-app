package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.NewsItem;
import com.red_escuela.backend.announcement.repository.NewsItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class NewsItemReader {

    private final NewsItemRepository newsItemRepository;

    private final Clock clock;

    public NewsItemReader(NewsItemRepository newsItemRepository, Clock clock) {
        this.newsItemRepository = newsItemRepository;
        this.clock = clock;
    }

    public List<NewsItem> listAll() {
        return newsItemRepository.findAllByOrderByDisplayOrderAscIdAsc();
    }

    public List<NewsItem> listVisibleTo(Collection<String> roles) {
        return newsItemRepository.findVisible(LocalDate.now(clock), roles);
    }
}
