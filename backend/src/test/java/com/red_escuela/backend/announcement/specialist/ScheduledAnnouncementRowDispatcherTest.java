package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.announcement.repository.AnnouncementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduledAnnouncementRowDispatcherTest {

    @Mock
    private AnnouncementRepository announcementRepository;
    @Mock
    private AnnouncementDispatcher dispatcher;
    @InjectMocks
    private ScheduledAnnouncementRowDispatcher rowDispatcher;

    @Test
    void dispatchJobSkipsAlreadyPublishedAnnouncement() {
        Announcement announcement = mock(Announcement.class);
        when(announcement.isScheduled()).thenReturn(false);
        when(announcementRepository.findById(1L)).thenReturn(Optional.of(announcement));

        rowDispatcher.dispatchRow(1L, LocalDateTime.of(2026, 5, 4, 10, 0));

        verifyNoInteractions(dispatcher);
    }
}
