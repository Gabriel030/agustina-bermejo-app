package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.announcement.exception.AnnouncementAlreadySentException;
import com.red_escuela.backend.announcement.exception.AnnouncementExpiryInThePastException;
import com.red_escuela.backend.announcement.exception.AnnouncementNotFoundException;
import com.red_escuela.backend.announcement.exception.ScheduledDateInThePastException;
import com.red_escuela.backend.announcement.repository.AnnouncementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class PublishAnnouncementTransaction {

    private static final Logger log = LoggerFactory.getLogger(PublishAnnouncementTransaction.class);

    private final AnnouncementRepository announcementRepository;
    private final SectionMembershipChecker sectionMembership;
    private final AnnouncementDispatcher dispatcher;

    public PublishAnnouncementTransaction(AnnouncementRepository announcementRepository,
                                          SectionMembershipChecker sectionMembership,
                                          AnnouncementDispatcher dispatcher) {
        this.announcementRepository = announcementRepository;
        this.sectionMembership = sectionMembership;
        this.dispatcher = dispatcher;
    }

    @Transactional(readOnly = true)
    public int countRecipients(Long announcementId) {
        return dispatcher.countAudience(findPublishable(announcementId));
    }

    @Transactional
    public void publish(Long announcementId, LocalDateTime scheduledFor, LocalDateTime now) {
        Announcement announcement = findPublishable(announcementId);
        if (announcement.isExpiredOn(now.toLocalDate())) {
            throw new AnnouncementExpiryInThePastException(announcement.getExpiresAt());
        }
        if (scheduledFor == null) {
            int recipients = dispatcher.dispatchNow(announcement, now);
            log.info("Aviso enviado a mano: id={}, destinatarios={}", announcement.getId(), recipients);
            return;
        }
        if (!scheduledFor.isAfter(now)) {
            throw new ScheduledDateInThePastException(scheduledFor);
        }
        announcement.schedule(scheduledFor);
        announcement.setUpdatedAt(now);
        announcementRepository.save(announcement);
        log.info("Aviso programado desde borrador: id={}, sale={}", announcement.getId(), scheduledFor);
    }

    @Transactional
    public void unschedule(Long announcementId, LocalDateTime now) {
        Announcement announcement = findPublishable(announcementId);
        announcement.unschedule();
        announcement.setUpdatedAt(now);
        announcementRepository.save(announcement);
        log.info("Envio cancelado, el aviso vuelve a borrador: id={}", announcement.getId());
    }

    private Announcement findPublishable(Long announcementId) {
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new AnnouncementNotFoundException(announcementId));
        sectionMembership.requireCurrentInstructorOf(announcement.getSectionType(), announcement.getSectionId());
        sectionMembership.requireDraftAccess(announcement);
        if (announcement.isSent()) {
            throw new AnnouncementAlreadySentException(announcement.getId());
        }
        return announcement;
    }
}
