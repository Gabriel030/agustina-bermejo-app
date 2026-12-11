package com.red_escuela.backend.announcement.repository;

import com.red_escuela.backend.announcement.entity.NewsItem;
import com.red_escuela.backend.announcement.entity.NewsItemStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NewsItemRepository extends JpaRepository<NewsItem, Long> {

    List<NewsItem> findAllByOrderByCreatedAtDescIdDesc();

    List<NewsItem> findByStatusOrderByPublishedAtDescIdDesc(NewsItemStatus status);

    long countByStatus(NewsItemStatus status);
}
