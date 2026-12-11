package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.exception.SectionEnrollmentNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AcademicRecordEnrollmentOwnershipCheckerTest {

    @Mock
    private SectionEnrollmentFinder sectionEnrollmentFinder;

    @InjectMocks
    private AcademicRecordEnrollmentOwnershipChecker checker;

    private SubjectSectionEnrollment enrollment(EnrollmentStatus status) {
        SubjectSection section = mock(SubjectSection.class);
        lenient().when(section.getId()).thenReturn(5L);
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStatus(status);
        enrollment.setSubjectSection(section);
        return enrollment;
    }

    @Test
    void activeEnrollmentResolvesItsSectionId() {
        SubjectSectionEnrollment enrollment = enrollment(EnrollmentStatus.IN_PROGRESS);
        when(sectionEnrollmentFinder.requireProgramEnrollmentOf(4L, 7L)).thenReturn(enrollment);

        assertThat(checker.requireLiveProgramSectionIdOf(4L, 7L)).isEqualTo(5L);
    }

    @Test
    void withdrawnEnrollmentIsRejected() {
        SubjectSectionEnrollment enrollment = enrollment(EnrollmentStatus.WITHDRAWN);
        when(sectionEnrollmentFinder.requireProgramEnrollmentOf(4L, 7L)).thenReturn(enrollment);

        assertThatThrownBy(() -> checker.requireLiveProgramSectionIdOf(4L, 7L))
                .isInstanceOf(SectionEnrollmentNotFoundException.class);
    }
}
