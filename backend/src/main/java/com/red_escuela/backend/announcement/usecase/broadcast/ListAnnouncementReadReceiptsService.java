package com.red_escuela.backend.announcement.usecase.broadcast;

import com.red_escuela.backend.announcement.dto.AnnouncementRecipientPage;
import com.red_escuela.backend.announcement.dto.AnnouncementRecipientResponse;
import com.red_escuela.backend.announcement.specialist.AnnouncementReadReceiptReader;
import com.red_escuela.backend.announcement.dto.RecipientPageQuery;
import com.red_escuela.backend.announcement.specialist.RecipientSummaryPage;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListAnnouncementReadReceiptsService implements ListAnnouncementReadReceiptsUseCase {

    private final AnnouncementReadReceiptReader receiptReader;

    public ListAnnouncementReadReceiptsService(AnnouncementReadReceiptReader receiptReader) {
        this.receiptReader = receiptReader;
    }

    @Override
    public AnnouncementRecipientPage list(Long announcementId, RecipientPageQuery query) {
        return toPage(receiptReader.listReceipts(announcementId, query.likePattern(), query.toPageable()));
    }

    @Override
    public AnnouncementRecipientPage listAsSectionInstructor(Long announcementId, RecipientPageQuery query) {
        return toPage(receiptReader.listReceiptsForSectionInstructor(announcementId, query.likePattern(), query.toPageable()));
    }

    private static AnnouncementRecipientPage toPage(RecipientSummaryPage page) {
        List<AnnouncementRecipientResponse> items = page.items().stream()
                .map(recipient -> new AnnouncementRecipientResponse(recipient.studentId(), recipient.file(),
                        recipient.fullName(), recipient.readAt()))
                .toList();
        return new AnnouncementRecipientPage(items, page.totalElements());
    }
}
