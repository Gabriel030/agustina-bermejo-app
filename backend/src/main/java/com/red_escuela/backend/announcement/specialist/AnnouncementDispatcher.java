package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.announcement.entity.AnnouncementRecipient;
import com.red_escuela.backend.announcement.entity.AudienceSpec;
import com.red_escuela.backend.announcement.exception.EmptyAudienceException;
import com.red_escuela.backend.announcement.repository.AnnouncementRecipientRepository;
import com.red_escuela.backend.announcement.repository.AnnouncementRepository;
import com.red_escuela.backend.announcement.specialist.audience.AudienceSegmentResolver;
import com.red_escuela.backend.announcement.specialist.audience.SectionSnapshot;
import com.red_escuela.backend.announcement.specialist.audience.StudentSnapshot;
import com.red_escuela.backend.identity.entity.Student;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AnnouncementDispatcher {

    private static final Logger log = LoggerFactory.getLogger(AnnouncementDispatcher.class);

    private final AnnouncementRepository announcementRepository;
    private final AnnouncementRecipientRepository recipientRepository;
    private final AudienceSegmentResolver audienceService;
    private final ApplicationEventPublisher eventPublisher;

    public AnnouncementDispatcher(AnnouncementRepository announcementRepository,
                                  AnnouncementRecipientRepository recipientRepository,
                                  AudienceSegmentResolver audienceService,
                                  ApplicationEventPublisher eventPublisher) {
        this.announcementRepository = announcementRepository;
        this.recipientRepository = recipientRepository;
        this.audienceService = audienceService;
        this.eventPublisher = eventPublisher;
    }

    public int publishNow(Announcement announcement) {
        List<StudentSnapshot> matched = resolveAudience(announcement);
        if (matched.isEmpty()) {
            throw new EmptyAudienceException();
        }
        return freezeAndNotify(announcement, matched);
    }

    public int dispatchNow(Announcement announcement, LocalDateTime when) {
        List<StudentSnapshot> matched = resolveAudience(announcement);
        if (matched.isEmpty()) {
            throw new EmptyAudienceException();
        }
        announcement.markAsSent(when);
        return freezeAndNotify(announcement, matched);
    }

    public int countAudience(Announcement announcement) {
        return resolveAudience(announcement).size();
    }

    public int dispatchScheduled(Announcement announcement, LocalDateTime when) {
        List<StudentSnapshot> matched = resolveAudience(announcement);
        announcement.markAsSent(when);
        int sent = freezeAndNotify(announcement, matched);
        if (sent == 0) {
            log.warn("Aviso programado enviado a cero destinatarios: id={}, comision={}/{}, segmento={}",
                    announcement.getId(), announcement.getSectionType(), announcement.getSectionId(),
                    announcement.getAudienceSpec().getKey());
        }
        return sent;
    }

    private List<StudentSnapshot> resolveAudience(Announcement announcement) {
        SectionSnapshot section = audienceService.snapshotOf(announcement.getSectionType(), announcement.getSectionId());
        AudienceSpec spec = announcement.getAudienceSpec() == null
                ? AudienceSpec.wholeSection() : announcement.getAudienceSpec();
        return audienceService.resolve(section, spec);
    }

    private int freezeAndNotify(Announcement announcement, List<StudentSnapshot> matched) {
        List<Student> students = matched.stream().map(StudentSnapshot::student).toList();
        students.forEach(student -> recipientRepository.save(
                AnnouncementRecipient.builder().announcement(announcement).student(student).build()));

        Announcement saved = announcementRepository.save(announcement);

        eventPublisher.publishEvent(AnnouncementEventFactory.publishedEventOf(saved, sectionNameOf(saved), students));
        return students.size();
    }

    private String sectionNameOf(Announcement announcement) {
        return announcement.getSubjectSection() != null
                ? AnnouncementSectionNameResolver.of(announcement.getSubjectSection())
                : AnnouncementSectionNameResolver.of(announcement.getCourseSubjectSection());
    }
}
