package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.dto.SaveNewsItemRequest;
import com.red_escuela.backend.announcement.entity.NewsItem;
import com.red_escuela.backend.announcement.entity.NewsItemStatus;
import com.red_escuela.backend.announcement.exception.NewsItemAudienceRequiredException;
import com.red_escuela.backend.announcement.exception.NewsItemNotFoundException;
import com.red_escuela.backend.announcement.exception.NewsItemVisibilityRangeInvalidException;
import com.red_escuela.backend.announcement.exception.PublishedNewsItemLimitReachedException;
import com.red_escuela.backend.announcement.repository.NewsItemRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    public NewsItem create(SaveNewsItemRequest request) {
        requireValidRange(request);
        LocalDateTime now = LocalDateTime.now(clock);
        NewsItem item = NewsItem.builder()
                .title(request.title().trim())
                .body(request.body().trim())
                .linkUrl(blankToNull(request.linkUrl()))
                .visibleFrom(request.visibleFrom())
                .visibleUntil(request.visibleUntil())
                .displayOrder(newsItemRepository.nextFirstDisplayOrder())
                .createdById(currentActorFinder.currentPersonId())
                .createdAt(now)
                .updatedAt(now)
                .build();
        item.getAudience().addAll(audienceOf(request));
        return newsItemRepository.save(item);
    }

    @Transactional
    public NewsItem update(Long id, SaveNewsItemRequest request) {
        requireValidRange(request);
        NewsItem item = find(id);
        item.rewrite(request.title().trim(), request.body().trim(), blankToNull(request.linkUrl()), request.visibleFrom(),
                request.visibleUntil(), request.audience() == null ? new HashSet<>(item.getAudience()) : audienceOf(request),
                LocalDateTime.now(clock));
        return item;
    }

    @Transactional
    public List<NewsItem> reorder(List<Long> ids) {
        Map<Long, NewsItem> byId = newsItemRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(NewsItem::getId, Function.identity()));
        int position = 1;
        for (Long id : ids.stream().distinct().filter(byId::containsKey).toList()) {
            byId.get(id).moveTo(position++);
        }
        return newsItemRepository.findAllByOrderByDisplayOrderAscIdAsc();
    }

    @Transactional
    public NewsItem publish(Long id) {
        NewsItem item = find(id);
        if (!item.isPublished()) {
            if (item.getAudience().isEmpty()) {
                throw new NewsItemAudienceRequiredException();
            }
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

    private void requireValidRange(SaveNewsItemRequest request) {
        if (request.visibleFrom() != null && request.visibleUntil() != null && request.visibleUntil().isBefore(request.visibleFrom())) {
            throw new NewsItemVisibilityRangeInvalidException();
        }
    }

    private Set<String> audienceOf(SaveNewsItemRequest request) {
        return request.audience() == null ? new HashSet<>(Set.of("ALUMNO")) : new HashSet<>(request.audience());
    }

    private NewsItem find(Long id) {
        return newsItemRepository.findById(id).orElseThrow(() -> new NewsItemNotFoundException(id));
    }

    private String blankToNull(String value) {
        return Optional.ofNullable(value).map(String::trim).filter(text -> !text.isEmpty()).orElse(null);
    }
}
