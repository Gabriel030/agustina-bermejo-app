package com.red_escuela.backend.announcement.usecase.broadcast;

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
    public void publish(Long announcementId) {
        publishAnnouncementTransaction.publish(announcementId, ApplicationTime.now());
    }
}
