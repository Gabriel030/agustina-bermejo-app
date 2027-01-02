package com.red_escuela.backend.announcement.usecase.broadcast;

import java.time.LocalDateTime;

public interface PublishAnnouncementUseCase {

    int countRecipients(Long announcementId);

    void publish(Long announcementId, LocalDateTime scheduledFor);

    void unschedule(Long announcementId);
}
