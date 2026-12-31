package com.red_escuela.backend.announcement.usecase.broadcast;

public interface PublishAnnouncementUseCase {

    int countRecipients(Long announcementId);

    void publish(Long announcementId);
}
