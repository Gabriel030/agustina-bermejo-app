package com.red_escuela.backend.billing.service;

import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBillingTemplateAssigner;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;

class ProgramEnrollmentBillingSetupTest {

    private static final Long ENROLLMENT_ID = 5L;

    private final ProgramEnrollmentRepository enrollmentRepository = mock(ProgramEnrollmentRepository.class);
    private final ProgramEnrollmentBillingSetup setup = new ProgramEnrollmentBillingSetup(new ProgramEnrollmentBillingTemplateAssigner(enrollmentRepository), mock(InvoiceRepository.class));

    @Test
    void cohortWithoutTemplateLeavesTheEnrollmentWithoutBillingTemplate() {
        ProgramCohort cohort = mock(ProgramCohort.class);
        when(cohort.getTemplateId()).thenReturn(null);
        ProgramEnrollment enrollment = mock(ProgramEnrollment.class);
        when(enrollment.getCurrentBillingTemplateId()).thenReturn(null);
        when(enrollment.getProgramCohort()).thenReturn(cohort);
        when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));

        setup.assignTemplateIfMissing(ENROLLMENT_ID);

        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void cohortWithTemplateAssignsItToTheEnrollmentLoadedById() {
        ProgramCohort cohort = mock(ProgramCohort.class);
        when(cohort.getTemplateId()).thenReturn(55L);
        ProgramEnrollment enrollment = mock(ProgramEnrollment.class);
        when(enrollment.getCurrentBillingTemplateId()).thenReturn(null);
        when(enrollment.getProgramCohort()).thenReturn(cohort);
        when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));

        setup.assignTemplateIfMissing(ENROLLMENT_ID);

        verify(enrollment).setCurrentBillingTemplateId(55L);
        verify(enrollmentRepository).save(enrollment);
    }

    @Test
    void anEnrollmentThatAlreadyHasATemplateKeepsIt() {
        ProgramEnrollment enrollment = mock(ProgramEnrollment.class);
        when(enrollment.getCurrentBillingTemplateId()).thenReturn(9L);
        when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));

        setup.assignTemplateIfMissing(ENROLLMENT_ID);

        verify(enrollment, never()).setCurrentBillingTemplateId(any());
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void anUnknownEnrollmentFailsInsteadOfBeingSilentlySkipped() {
        when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> setup.assignTemplateIfMissing(ENROLLMENT_ID)).isInstanceOf(NoSuchElementException.class);
    }
}
