package com.red_escuela.backend.announcement.specialist;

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
    public NewsItem create(String title, String body, String linkUrl) {
        LocalDateTime now = LocalDateTime.now(clock);
        return newsItemRepository.save(NewsItem.builder()
                .title(title.trim())
                .body(body.trim())
                .linkUrl(blankToNull(linkUrl))
                .createdById(currentActorFinder.currentPersonId())
                .createdAt(now)
                .updatedAt(now)
                .build());
    }

    @Transactional
    public NewsItem update(Long id, String title, String body, String linkUrl) {
        NewsItem item = find(id);
        item.rewrite(title.trim(), body.trim(), blankToNull(linkUrl), LocalDateTime.now(clock));
        return item;
    }

    @Transactional
    public NewsItem publish(Long id) {
        NewsItem item = find(id);
        if (!item.isPublished()) {
            requireRoomToPublish();
            item.publish(currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        }
        return item;
    }

    @Transactional
    public NewsItem withdraw(Long id) {
        NewsItem item = find(id);
        if (item.isPublished()) {
            item.withdraw(LocalDateTime.now(clock));
        }
        return item;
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
