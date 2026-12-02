package com.red_escuela.backend.announcement.repository;

import com.red_escuela.backend.announcement.entity.AnnouncementRecipient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface AnnouncementRecipientRepository extends JpaRepository<AnnouncementRecipient, Long> {

    interface ReadCounts {

        Long getAnnouncementId();

        long getTotal();

        long getReadCount();
    }

    interface ReadTime {

        Long getAnnouncementId();

        LocalDateTime getReadAt();
    }

    @Query("""
            select r.announcement.id as announcementId, r.readAt as readAt
            from AnnouncementRecipient r
            where r.student.id = :studentId and r.announcement.id in :ids and r.readAt is not null
            """)
    List<ReadTime> findReadTimes(@Param("studentId") Long studentId, @Param("ids") Collection<Long> ids);

    List<AnnouncementRecipient> findByAnnouncementId(Long announcementId);

    @Query(value = """
            select r from AnnouncementRecipient r
            join fetch r.student s join fetch s.person p
            where r.announcement.id = :announcementId
              and (lower(concat(p.name, ' ', p.lastname)) like :pattern escape '\\'
                   or lower(coalesce(p.file, '')) like :pattern escape '\\')
            order by concat(p.name, ' ', p.lastname), r.id
            """,
            countQuery = """
            select count(r) from AnnouncementRecipient r
            join r.student s join s.person p
            where r.announcement.id = :announcementId
              and (lower(concat(p.name, ' ', p.lastname)) like :pattern escape '\\'
                   or lower(coalesce(p.file, '')) like :pattern escape '\\')
            """)
    Page<AnnouncementRecipient> findPageByAnnouncementIdAndSearch(@Param("announcementId") Long announcementId,
                                                                  @Param("pattern") String pattern, Pageable pageable);

    boolean existsByAnnouncementIdAndStudentId(Long announcementId, Long studentId);

    void deleteByAnnouncementId(Long announcementId);

    @Query("""
            select r.announcement.id as announcementId, count(r) as total, count(r.readAt) as readCount
            from AnnouncementRecipient r
            where r.announcement.id in :ids
            group by r.announcement.id
            """)
    List<ReadCounts> countReadByAnnouncementIds(@Param("ids") Collection<Long> ids);

    @Modifying
    @Query("""
            update AnnouncementRecipient r set r.readAt = :readAt
            where r.announcement.id = :announcementId
              and r.student.id = :studentId
              and r.readAt is null
              and exists (select 1 from Announcement a where a.id = :announcementId
                          and a.status = com.red_escuela.backend.announcement.entity.AnnouncementStatus.SENT)
            """)
    int markReadIfUnread(@Param("announcementId") Long announcementId,
                         @Param("studentId") Long studentId,
                         @Param("readAt") LocalDateTime readAt);
}
