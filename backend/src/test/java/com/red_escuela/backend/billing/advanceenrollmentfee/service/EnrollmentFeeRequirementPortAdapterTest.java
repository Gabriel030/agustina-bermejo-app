package com.red_escuela.backend.billing.advanceenrollmentfee.service;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.billing.planning.domain.EnrollmentFeeRequirementScope;
import com.red_escuela.backend.billing.service.EnrollmentFeeRequirementService;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeRequirementPurpose;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EnrollmentFeeRequirementPortAdapterTest {

    private final ProgramEnrollmentFinder programEnrollmentFinder = mock(ProgramEnrollmentFinder.class);
    private final AcademicReferenceFinder academicReferenceFinder = mock(AcademicReferenceFinder.class);
    private final EnrollmentFeeRequirementService requirementService = mock(EnrollmentFeeRequirementService.class);
    private final CurrentBillingModePort billingMode = mock(CurrentBillingModePort.class);
    private final EnrollmentFeeRequirementPortAdapter adapter =
            new EnrollmentFeeRequirementPortAdapter(programEnrollmentFinder, academicReferenceFinder, requirementService, billingMode);

    @ParameterizedTest
    @EnumSource(value = BillingMode.class, names = {"OFF", "MIRROR"})
    @Tag("D-546")
    void neitherDemandsNorReportsEnrollmentFeesOutsideFullBilling(BillingMode mode) {
        when(billingMode.currentMode()).thenReturn(mode);

        adapter.requireForTerm(1L, 2L, EnrollmentFeeRequirementPurpose.SUBJECT_ENROLLMENT);
        adapter.requireForCurrentPeriod(1L, EnrollmentFeeRequirementPurpose.EXAM_REGISTRATION);

        assertThat(adapter.statusOf(1L)).isEmpty();
        verifyNoInteractions(requirementService);
    }

    @Test
    void demandsAndReportsEnrollmentFeesWhileBillingIsFull() {
        when(billingMode.currentMode()).thenReturn(BillingMode.FULL);

        adapter.requireForTerm(1L, 2L, EnrollmentFeeRequirementPurpose.SUBJECT_ENROLLMENT);
        adapter.requireForCurrentPeriod(1L, EnrollmentFeeRequirementPurpose.EXAM_REGISTRATION);
        adapter.statusOf(1L);

        verify(requirementService).requireForTerm(any(), any(), eq(EnrollmentFeeRequirementScope.SUBJECT_ENROLLMENT));
        verify(requirementService).requireForCurrentPeriod(any(), eq(EnrollmentFeeRequirementScope.EXAM_REGISTRATION));
        verify(requirementService).statusOf(any());
    }
}
