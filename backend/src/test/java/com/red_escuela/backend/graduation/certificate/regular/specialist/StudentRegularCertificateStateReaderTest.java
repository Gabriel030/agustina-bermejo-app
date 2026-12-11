package com.red_escuela.backend.graduation.certificate.regular.specialist;

import com.red_escuela.backend.graduation.certificate.regular.dto.RegularUnavailabilityType;
import com.red_escuela.backend.graduation.certificate.regular.dto.RegularityVerdict;
import com.red_escuela.backend.graduation.certificate.regular.dto.StudentRegularCertificateStateResponse;
import com.red_escuela.backend.graduation.certificate.regular.entity.RegularityKind;
import com.red_escuela.backend.graduation.certificate.regular.repository.RegularCertificateRequestRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("D-541")
@Tag("D-013")
class StudentRegularCertificateStateReaderTest {

    private static final Long ENROLLMENT_ID = 5L;
    private static final Long STUDENT_ID = 9L;

    private final RegularityEvaluator evaluator = mock(RegularityEvaluator.class);
    private final OverdueDebtProbe probe = mock(OverdueDebtProbe.class);
    private final StudentRegularCertificateStateReader reader = new StudentRegularCertificateStateReader(
            mock(RegularEnrollmentFactsFinder.class), mock(RegularCertificateReader.class),
            mock(RegularCertificateRequestRepository.class), evaluator, mock(RegularStandingGate.class), probe);

    StudentRegularCertificateStateReaderTest() {
        RegularityVerdict verdict = mock(RegularityVerdict.class);
        when(verdict.institutionallyRegular()).thenReturn(true);
        when(evaluator.evaluate(RegularityKind.PROGRAM, ENROLLMENT_ID)).thenReturn(verdict);
    }

    @Test
    void unpaidEnrollmentFeeWithNothingOverdueIsFlaggedAsPendingFee() {
        when(probe.isEnrollmentFeePaid(RegularityKind.PROGRAM, ENROLLMENT_ID)).thenReturn(false);

        StudentRegularCertificateStateResponse state = state();

        assertThat(state.unavailableType()).isEqualTo(RegularUnavailabilityType.PAYMENTS);
        assertThat(state.enrollmentFeePending()).isTrue();
    }

    @Test
    void overdueDebtIsNotReportedAsAPendingEnrollmentFee() {
        when(probe.hasOverdueDebt(STUDENT_ID)).thenReturn(true);

        StudentRegularCertificateStateResponse state = state();

        assertThat(state.unavailableType()).isEqualTo(RegularUnavailabilityType.PAYMENTS);
        assertThat(state.enrollmentFeePending()).isFalse();
    }

    private StudentRegularCertificateStateResponse state() {
        return reader.stateOf(RegularityKind.PROGRAM, ENROLLMENT_ID, STUDENT_ID);
    }
}
