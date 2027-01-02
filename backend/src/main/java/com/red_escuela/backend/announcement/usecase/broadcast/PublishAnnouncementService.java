package com.red_escuela.backend.announcement.usecase.broadcast;

import java.time.LocalDateTime;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.announcement.specialist.PublishAnnouncementTransaction;

@UseCase
public class PublishAnnouncementService implements PublishAnnouncementUseCase {

    private final PublishAnnouncementTransaction publishAnnouncementTransaction;

    public PublishAnnouncementService(PublishAnnouncementTransaction publishAnnouncementTransaction) {
        this.publishAnnouncementTransaction = publishAnnouncementTransaction;
    }

    @Override
    public int countRecipients(Long announcementId) {
        return publishAnnouncementTransaction.countRecipients(announcementId);
    }

    @Override
    public void publish(Long announcementId, LocalDateTime scheduledFor) {
        publishAnnouncementTransaction.publish(announcementId, scheduledFor, ApplicationTime.now());
    }

    @Override
    public void unschedule(Long announcementId) {
        publishAnnouncementTransaction.unschedule(announcementId, ApplicationTime.now());
    }
}
