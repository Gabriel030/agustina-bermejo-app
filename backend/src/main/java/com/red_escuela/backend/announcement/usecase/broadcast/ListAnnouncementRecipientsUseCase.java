package com.red_escuela.backend.announcement.usecase.broadcast;

import com.red_escuela.backend.announcement.dto.AnnouncementRecipientPage;
import com.red_escuela.backend.announcement.dto.RecipientPageQuery;

public interface ListAnnouncementRecipientsUseCase {

    AnnouncementRecipientPage list(Long announcementId, RecipientPageQuery query);
}
