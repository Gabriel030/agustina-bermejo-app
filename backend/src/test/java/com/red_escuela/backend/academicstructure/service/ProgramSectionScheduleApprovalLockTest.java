package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.UpdateSectionRequest;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.exception.SectionScheduleRequiresApprovalException;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgramSectionScheduleApprovalLockTest {

    private static final Long SECTION_ID = 5L;

    @Mock
    private SubjectSectionRepository sectionRepository;
    @Mock
    private CapacityChangeEvents capacityChangeEvents;
    @InjectMocks
    private SubjectSectionService service;

    private SubjectSection section;

    @BeforeEach
    void setUp() {
        section = new SubjectSection();
        section.setId(SECTION_ID);
        section.setSchedule("Lunes 18 a 20");
        section.setCapacity(30);
        lenient().when(sectionRepository.findById(SECTION_ID)).thenReturn(Optional.of(section));
        lenient().when(sectionRepository.save(any(SubjectSection.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void changingScheduleOfSectionInApprovedCycleFailsWithConflict() {
        section.setAcademicOfferingCycle(cycleWith(AcademicOfferingCycleStatus.APPROVED));

        assertThatThrownBy(() -> service.update(SECTION_ID, new UpdateSectionRequest(null, "Martes 18 a 20", null, null)))
                .isInstanceOf(SectionScheduleRequiresApprovalException.class);
    }

    @Test
    void changingCapacityOfSectionInApprovedCycleSucceeds() {
        section.setAcademicOfferingCycle(cycleWith(AcademicOfferingCycleStatus.APPROVED));

        var updated = service.update(SECTION_ID, new UpdateSectionRequest(null, null, 40, null));

        assertThat(updated.getCapacity()).isEqualTo(40);
    }

    @Test
    void sendingTheSameScheduleInApprovedCycleSucceeds() {
        section.setAcademicOfferingCycle(cycleWith(AcademicOfferingCycleStatus.APPROVED));

        var updated = service.update(SECTION_ID, new UpdateSectionRequest(null, "Lunes 18 a 20", 35, null));

        assertThat(updated.getCapacity()).isEqualTo(35);
    }

    @Test
    void changingScheduleOfSectionInDraftCycleSucceeds() {
        section.setAcademicOfferingCycle(cycleWith(AcademicOfferingCycleStatus.DRAFT));

        var updated = service.update(SECTION_ID, new UpdateSectionRequest(null, "Martes 18 a 20", null, null));

        assertThat(updated.getSchedule()).isEqualTo("Martes 18 a 20");
    }

    @Test
    void changingScheduleOfSectionWithoutCycleSucceeds() {
        var updated = service.update(SECTION_ID, new UpdateSectionRequest(null, "Martes 18 a 20", null, null));

        assertThat(updated.getSchedule()).isEqualTo("Martes 18 a 20");
    }

    private AcademicOfferingCycle cycleWith(AcademicOfferingCycleStatus status) {
        AcademicOfferingCycle cycle = new AcademicOfferingCycle();
        cycle.setStatus(status);
        return cycle;
    }
}
