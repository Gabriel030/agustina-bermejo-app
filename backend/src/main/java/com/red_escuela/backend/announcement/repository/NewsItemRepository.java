package com.red_escuela.backend.announcement.repository;

import com.red_escuela.backend.announcement.entity.NewsItem;
import com.red_escuela.backend.announcement.entity.NewsItemStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface NewsItemRepository extends JpaRepository<NewsItem, Long> {

    List<NewsItem> findAllByOrderByDisplayOrderAscIdAsc();

    @Query("""
            select distinct item from NewsItem item join item.audience role
            where item.status = com.red_escuela.backend.announcement.entity.NewsItemStatus.PUBLISHED
              and (item.visibleFrom is null or item.visibleFrom <= :today)
              and (item.visibleUntil is null or item.visibleUntil >= :today)
              and role in :roles
            order by item.displayOrder asc, item.id asc
            """)
    List<NewsItem> findVisible(@Param("today") LocalDate today, @Param("roles") Collection<String> roles);

    @Query("select coalesce(min(item.displayOrder), 1) - 1 from NewsItem item")
    int nextFirstDisplayOrder();

    long countByStatus(NewsItemStatus status);
}
