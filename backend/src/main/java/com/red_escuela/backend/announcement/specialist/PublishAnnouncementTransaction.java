package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.announcement.exception.AnnouncementAlreadySentException;
import com.red_escuela.backend.announcement.exception.AnnouncementNotFoundException;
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
    public void publish(Long announcementId, LocalDateTime now) {
        Announcement announcement = findPublishable(announcementId);
        int recipients = dispatcher.dispatchNow(announcement, now);
        log.info("Aviso programado enviado a mano: id={}, destinatarios={}", announcement.getId(), recipients);
    }

    private Announcement findPublishable(Long announcementId) {
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new AnnouncementNotFoundException(announcementId));
        sectionMembership.requireCurrentInstructorOf(announcement.getSectionType(), announcement.getSectionId());
        if (!announcement.isScheduled()) {
            throw new AnnouncementAlreadySentException(announcement.getId());
        }
        return announcement;
    }
}
