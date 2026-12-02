package com.red_escuela.backend.announcement.usecase.broadcast;

import com.red_escuela.backend.announcement.dto.AnnouncementRecipientPage;
import com.red_escuela.backend.announcement.dto.RecipientPageQuery;
import com.red_escuela.backend.announcement.exception.NotSectionInstructorException;
import com.red_escuela.backend.announcement.specialist.AnnouncementReadReceiptReader;
import com.red_escuela.backend.announcement.specialist.AnnouncementRecipientReader.RecipientSummary;
import com.red_escuela.backend.announcement.specialist.RecipientSummaryPage;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListAnnouncementRecipientsServiceTest {

    private static final RecipientPageQuery QUERY = RecipientPageQuery.of("ana", 2, 10);
    private static final LocalDateTime READ_AT = LocalDateTime.of(2026, 11, 6, 9, 30);

    private final AnnouncementReadReceiptReader receiptReader = mock(AnnouncementReadReceiptReader.class);
    private final ListAnnouncementRecipientsService instructorView = new ListAnnouncementRecipientsService(receiptReader);

    @Test
    void hidesReadAtFromTheInstructorAndKeepsTheTotal() {
        when(receiptReader.listReceiptsForSectionInstructor(7L, QUERY.likePattern(), QUERY.toPageable()))
                .thenReturn(new RecipientSummaryPage(List.of(new RecipientSummary(1L, "A-1", "Ana Paz", READ_AT)), 41));

        AnnouncementRecipientPage result = instructorView.list(7L, QUERY);

        assertThat(result.totalElements()).isEqualTo(41);
        assertThat(result.items()).singleElement().satisfies(recipient -> assertThat(recipient.readAt()).isNull());
    }

    @Test
    void rejectsAnInstructorOfAnotherSection() {
        when(receiptReader.listReceiptsForSectionInstructor(7L, QUERY.likePattern(), QUERY.toPageable()))
                .thenThrow(new NotSectionInstructorException(30L));

        assertThatThrownBy(() -> instructorView.list(7L, QUERY)).isInstanceOf(NotSectionInstructorException.class);
    }

    @Test
    void showsReadAtToStaffThroughTheReadReceiptsView() {
        when(receiptReader.listReceipts(7L, QUERY.likePattern(), QUERY.toPageable()))
                .thenReturn(new RecipientSummaryPage(List.of(new RecipientSummary(1L, "A-1", "Ana Paz", READ_AT)), 1));

        AnnouncementRecipientPage result = new ListAnnouncementReadReceiptsService(receiptReader).list(7L, QUERY);

        assertThat(result.items()).singleElement().satisfies(recipient -> assertThat(recipient.readAt()).isEqualTo(READ_AT));
    }
}
