package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.announcement.entity.AnnouncementStatus;
import com.red_escuela.backend.announcement.entity.SectionType;
import com.red_escuela.backend.announcement.exception.AnnouncementAlreadySentException;
import com.red_escuela.backend.announcement.exception.AnnouncementExpiryInThePastException;
import com.red_escuela.backend.announcement.exception.NotSectionInstructorException;
import com.red_escuela.backend.announcement.repository.AnnouncementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PublishAnnouncementTransactionTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 5, 4, 10, 0);

    @Mock
    private AnnouncementRepository announcementRepository;
    @Mock
    private SectionMembershipChecker sectionMembership;
    @Mock
    private AnnouncementDispatcher dispatcher;
    @InjectMocks
    private PublishAnnouncementTransaction transaction;

    @Test
    void publishingScheduledAnnouncementSendsItToCurrentAudience() {
        Announcement announcement = announcementWithStatus(AnnouncementStatus.SCHEDULED);

        transaction.publish(1L, null, NOW);

        verify(dispatcher).dispatchNow(announcement, NOW);
    }

    @Test
    void publishingSentAnnouncementReturnsConflict() {
        announcementWithStatus(AnnouncementStatus.SENT);

        assertThatThrownBy(() -> transaction.publish(1L, null, NOW))
                .isInstanceOf(AnnouncementAlreadySentException.class);
        verify(dispatcher, never()).dispatchNow(any(), any());
    }

    @Test
    void instructorOfAnotherSectionCannotPublish() {
        announcementWithStatus(AnnouncementStatus.SCHEDULED);
        doThrow(new NotSectionInstructorException(7L))
                .when(sectionMembership).requireCurrentInstructorOf(SectionType.PROGRAM, 7L);

        assertThatThrownBy(() -> transaction.publish(1L, null, NOW))
                .isInstanceOf(NotSectionInstructorException.class);
        verify(dispatcher, never()).dispatchNow(any(), any());
    }

    @Test
    void unschedulingReturnsAnnouncementToDraft() {
        Announcement announcement = announcementWithStatus(AnnouncementStatus.SCHEDULED);

        transaction.unschedule(1L, NOW);

        verify(announcement).unschedule();
        verify(announcementRepository).save(announcement);
    }

    @Test
    void unschedulingSentAnnouncementReturnsConflict() {
        Announcement announcement = announcementWithStatus(AnnouncementStatus.SENT);

        assertThatThrownBy(() -> transaction.unschedule(1L, NOW))
                .isInstanceOf(AnnouncementAlreadySentException.class);
        verify(announcement, never()).unschedule();
    }

    @Test
    void publishingDraftWithDateSchedulesItWithoutSending() {
        Announcement announcement = announcementWithStatus(AnnouncementStatus.DRAFT);

        transaction.publish(1L, NOW.plusDays(1), NOW);

        verify(announcement).schedule(NOW.plusDays(1));
        verify(dispatcher, never()).dispatchNow(any(), any());
    }

    @Test
    void publishingDraftWithPastExpiryIsRejected() {
        Announcement announcement = announcementWithStatus(AnnouncementStatus.DRAFT);
        when(announcement.isExpiredOn(NOW.toLocalDate())).thenReturn(true);

        assertThatThrownBy(() -> transaction.publish(1L, null, NOW))
                .isInstanceOf(AnnouncementExpiryInThePastException.class);
        verify(dispatcher, never()).dispatchNow(any(), any());
    }

    private Announcement announcementWithStatus(AnnouncementStatus status) {
        Announcement announcement = mock(Announcement.class);
        when(announcement.getSectionType()).thenReturn(SectionType.PROGRAM);
        when(announcement.getSectionId()).thenReturn(7L);
        lenient().when(announcement.isSent()).thenReturn(status == AnnouncementStatus.SENT);
        when(announcementRepository.findById(1L)).thenReturn(Optional.of(announcement));
        return announcement;
    }
}
