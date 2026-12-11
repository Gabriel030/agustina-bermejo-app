package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.dto.SaveNewsItemRequest;
import com.red_escuela.backend.announcement.entity.NewsItem;
import com.red_escuela.backend.announcement.entity.NewsItemStatus;
import com.red_escuela.backend.announcement.exception.NewsItemNotFoundException;
import com.red_escuela.backend.announcement.exception.PublishedNewsItemLimitReachedException;
import com.red_escuela.backend.announcement.repository.NewsItemRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class NewsItemRecorder {

    public static final int MAX_PUBLISHED = 5;

    private final NewsItemRepository newsItemRepository;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public NewsItemRecorder(NewsItemRepository newsItemRepository, CurrentActorFinder currentActorFinder, Clock clock) {
        this.newsItemRepository = newsItemRepository;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public NewsItemResponse create(SaveNewsItemRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        return NewsItemResponse.from(newsItemRepository.save(NewsItem.builder()
                .title(request.title().trim())
                .body(request.body().trim())
                .linkUrl(blankToNull(request.linkUrl()))
                .createdById(currentActorFinder.currentPersonId())
                .createdAt(now)
                .updatedAt(now)
                .build()));
    }

    @Transactional
    public NewsItemResponse update(Long id, SaveNewsItemRequest request) {
        NewsItem item = find(id);
        item.rewrite(request.title().trim(), request.body().trim(), blankToNull(request.linkUrl()), LocalDateTime.now(clock));
        return NewsItemResponse.from(item);
    }

    @Transactional
    public NewsItemResponse publish(Long id) {
        NewsItem item = find(id);
        if (!item.isPublished()) {
            requireRoomToPublish();
            item.publish(currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        }
        return NewsItemResponse.from(item);
    }

    @Transactional
    public NewsItemResponse withdraw(Long id) {
        NewsItem item = find(id);
        if (item.isPublished()) {
            item.withdraw(LocalDateTime.now(clock));
        }
        return NewsItemResponse.from(item);
    }

    @Transactional
    public void delete(Long id) {
        newsItemRepository.delete(find(id));
    }

    private void requireRoomToPublish() {
        if (newsItemRepository.countByStatus(NewsItemStatus.PUBLISHED) >= MAX_PUBLISHED) {
            throw new PublishedNewsItemLimitReachedException(MAX_PUBLISHED);
        }
    }

    private NewsItem find(Long id) {
        return newsItemRepository.findById(id).orElseThrow(() -> new NewsItemNotFoundException(id));
    }

    private String blankToNull(String value) {
        return Optional.ofNullable(value).map(String::trim).filter(text -> !text.isEmpty()).orElse(null);
    }
}
