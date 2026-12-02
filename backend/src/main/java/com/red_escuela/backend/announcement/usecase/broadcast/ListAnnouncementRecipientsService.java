package com.red_escuela.backend.announcement.usecase.broadcast;

import com.red_escuela.backend.announcement.dto.AnnouncementRecipientPage;
import com.red_escuela.backend.announcement.dto.AnnouncementRecipientResponse;
import com.red_escuela.backend.announcement.dto.RecipientPageQuery;
import com.red_escuela.backend.announcement.specialist.AnnouncementReadReceiptReader;
import com.red_escuela.backend.announcement.specialist.RecipientSummaryPage;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListAnnouncementRecipientsService implements ListAnnouncementRecipientsUseCase {

    private final AnnouncementReadReceiptReader receiptReader;

    public ListAnnouncementRecipientsService(AnnouncementReadReceiptReader receiptReader) {
        this.receiptReader = receiptReader;
    }

    @Override
    public AnnouncementRecipientPage list(Long announcementId, RecipientPageQuery query) {
        RecipientSummaryPage page = receiptReader.listReceiptsForSectionInstructor(
                announcementId, query.likePattern(), query.toPageable());
        List<AnnouncementRecipientResponse> items = page.items().stream()
                .map(recipient -> new AnnouncementRecipientResponse(recipient.studentId(), recipient.file(), recipient.fullName(), null))
                .toList();
        return new AnnouncementRecipientPage(items, page.totalElements());
    }
}
