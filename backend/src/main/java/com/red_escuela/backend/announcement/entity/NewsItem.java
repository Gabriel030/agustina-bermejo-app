package com.red_escuela.backend.announcement.entity;

import jakarta.persistence.Column;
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

import java.time.LocalDateTime;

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

    @Column(name = "created_by_id", nullable = false)
    private Long createdById;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public boolean isPublished() {
        return status == NewsItemStatus.PUBLISHED;
    }

    public void rewrite(String title, String body, String linkUrl, LocalDateTime now) {
        this.title = title;
        this.body = body;
        this.linkUrl = linkUrl;
        this.updatedAt = now;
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
