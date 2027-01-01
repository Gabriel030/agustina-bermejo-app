package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.NewsItem;
import com.red_escuela.backend.announcement.entity.NewsItemStatus;
import com.red_escuela.backend.announcement.exception.NewsItemAudienceRequiredException;
import com.red_escuela.backend.announcement.exception.NewsItemAudienceRoleUnknownException;
import com.red_escuela.backend.announcement.exception.NewsItemNotFoundException;
import com.red_escuela.backend.announcement.exception.NewsItemVisibilityRangeInvalidException;
import com.red_escuela.backend.announcement.exception.PublishedNewsItemLimitReachedException;
import com.red_escuela.backend.announcement.repository.NewsItemRepository;
import com.red_escuela.backend.identity.api.AudienceRoleFinder;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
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
    private final AudienceRoleFinder audienceRoleFinder;

    public NewsItemRecorder(NewsItemRepository newsItemRepository, CurrentActorFinder currentActorFinder, Clock clock,
                            AudienceRoleFinder audienceRoleFinder) {
        this.newsItemRepository = newsItemRepository;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
        this.audienceRoleFinder = audienceRoleFinder;
    }

    @Transactional
    public NewsItem create(String title, String body, String linkUrl, LocalDate visibleFrom, LocalDate visibleUntil,
                           Set<String> audience) {
        requireValidRange(visibleFrom, visibleUntil);
        LocalDateTime now = LocalDateTime.now(clock);
        NewsItem item = NewsItem.builder()
                .title(title.trim())
                .body(body.trim())
                .linkUrl(blankToNull(linkUrl))
                .visibleFrom(visibleFrom)
                .visibleUntil(visibleUntil)
                .displayOrder(newsItemRepository.nextFirstDisplayOrder())
                .createdById(currentActorFinder.currentPersonId())
                .createdAt(now)
                .updatedAt(now)
                .build();
        item.getAudience().addAll(audienceOf(audience));
        return newsItemRepository.save(item);
    }

    @Transactional
    public NewsItem update(Long id, String title, String body, String linkUrl, LocalDate visibleFrom,
                           LocalDate visibleUntil, Set<String> audience) {
        requireValidRange(visibleFrom, visibleUntil);
        NewsItem item = find(id);
        item.rewrite(title.trim(), body.trim(), blankToNull(linkUrl), visibleFrom, visibleUntil,
                audience == null ? new HashSet<>(item.getAudience()) : audienceOf(audience), LocalDateTime.now(clock));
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

    private void requireValidRange(LocalDate visibleFrom, LocalDate visibleUntil) {
        if (visibleFrom != null && visibleUntil != null && visibleUntil.isBefore(visibleFrom)) {
            throw new NewsItemVisibilityRangeInvalidException();
        }
    }

    private Set<String> audienceOf(Set<String> audience) {
        if (audience == null) {
            return new HashSet<>(Set.of("ALUMNO"));
        }
        if (!audienceRoleFinder.addressableRoleNames().containsAll(audience)) {
            throw new NewsItemAudienceRoleUnknownException();
        }
        return new HashSet<>(audience);
    }

    private NewsItem find(Long id) {
        return newsItemRepository.findById(id).orElseThrow(() -> new NewsItemNotFoundException(id));
    }

    private String blankToNull(String value) {
        return Optional.ofNullable(value).map(String::trim).filter(text -> !text.isEmpty()).orElse(null);
    }
}
