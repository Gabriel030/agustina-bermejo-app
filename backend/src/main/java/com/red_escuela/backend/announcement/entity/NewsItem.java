package com.red_escuela.backend.announcement.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "news_item")
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Getter
public class NewsItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @Column(name = "body", nullable = false, length = 400)
    private String body;

    @Column(name = "link_url", length = 500)
    private String linkUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private NewsItemStatus status = NewsItemStatus.DRAFT;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "published_by_id")
    private Long publishedById;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "visible_from")
    private LocalDate visibleFrom;

    @Column(name = "visible_until")
    private LocalDate visibleUntil;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "news_item_audience", joinColumns = @JoinColumn(name = "news_item_id"))
    @Column(name = "role", nullable = false, length = 20)
    @Builder.Default
    private Set<String> audience = new HashSet<>();

    @Column(name = "created_by_id", nullable = false)
    private Long createdById;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public boolean isPublished() {
        return status == NewsItemStatus.PUBLISHED;
    }

    public void rewrite(String title, String body, String linkUrl, LocalDate visibleFrom, LocalDate visibleUntil,
                        Set<String> audience, LocalDateTime now) {
        this.title = title;
        this.body = body;
        this.linkUrl = linkUrl;
        this.visibleFrom = visibleFrom;
        this.visibleUntil = visibleUntil;
        this.audience.clear();
        this.audience.addAll(audience);
        this.updatedAt = now;
    }

    public void moveTo(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public void publish(Long publisherId, LocalDateTime now) {
        status = NewsItemStatus.PUBLISHED;
        publishedAt = now;
        publishedById = publisherId;
        updatedAt = now;
    }

    public void withdraw(LocalDateTime now) {
        status = NewsItemStatus.DRAFT;
        publishedAt = null;
        publishedById = null;
        updatedAt = now;
    }
}
