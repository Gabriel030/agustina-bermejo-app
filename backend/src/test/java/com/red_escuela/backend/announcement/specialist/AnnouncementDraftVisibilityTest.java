package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.announcement.entity.AnnouncementStatus;
import com.red_escuela.backend.announcement.repository.AnnouncementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnnouncementDraftVisibilityTest {

    @Mock
    private AnnouncementRepository announcementRepository;
    @Mock
    private SectionFinder sectionFinder;
    @Mock
    private AnnouncementReadCounter readCounter;
    @Mock
    private SectionMembershipChecker sectionMembership;
    @InjectMocks
    private StaffSectionAnnouncementReader reader;

    @Test
    void draftIsNotListedForSectionStaffReaders() {
        Announcement draft = Announcement.builder().id(1L).status(AnnouncementStatus.DRAFT).build();
        when(announcementRepository.findBySubjectSectionIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(draft));

        assertThat(reader.listForProgramSection(7L).announcements()).isEmpty();
    }
}
