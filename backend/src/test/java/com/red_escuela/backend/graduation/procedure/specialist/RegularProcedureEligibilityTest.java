package com.red_escuela.backend.graduation.procedure.specialist;

import com.red_escuela.backend.platform.api.BillingModeGate;
import com.red_escuela.backend.graduation.certificate.regular.dto.RegularityVerdict;
import com.red_escuela.backend.graduation.certificate.regular.entity.RegularityKind;
import com.red_escuela.backend.graduation.certificate.regular.specialist.CertificateExceptionConsumer;
import com.red_escuela.backend.graduation.certificate.regular.specialist.OverdueDebtProbe;
import com.red_escuela.backend.graduation.certificate.regular.specialist.RegularityEvaluator;
import com.red_escuela.backend.graduation.procedure.dto.ProcedureIneligibilityReason;
import com.red_escuela.backend.shared.module.BillingMode;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("D-541")
@Tag("D-013")
class RegularProcedureEligibilityTest {

    private static final Long STUDENT_ID = 9L;
    private static final Long ENROLLMENT_ID = 5L;

    private final OwnProgramEnrollmentResolver resolver = mock(OwnProgramEnrollmentResolver.class);
    private final RegularityEvaluator evaluator = mock(RegularityEvaluator.class);
    private final OverdueDebtProbe probe = mock(OverdueDebtProbe.class);
    private final BillingModeGate gate = mock(BillingModeGate.class);
    private final CertificateExceptionConsumer exceptionConsumer = mock(CertificateExceptionConsumer.class);
    private final RegularProcedureEligibility eligibility = new RegularProcedureEligibility(resolver, evaluator, probe, gate,
            mock(DailyIssuanceLimit.class), mock(ValidRegularCertificateProbe.class), exceptionConsumer);

    RegularProcedureEligibilityTest() {
        RegularityVerdict verdict = mock(RegularityVerdict.class);
        when(verdict.institutionallyRegular()).thenReturn(true);
        when(resolver.resolve(STUDENT_ID, null))
                .thenReturn(new OwnProgramEnrollmentResolver.Resolution(Optional.of(ENROLLMENT_ID), false));
        when(evaluator.evaluate(RegularityKind.PROGRAM, ENROLLMENT_ID)).thenReturn(verdict);
        when(gate.currentMode()).thenReturn(BillingMode.FULL);
    }

    @Test
    void unpaidEnrollmentFeeWithNothingOverdueAsksForTheFee() {
        when(probe.isEnrollmentFeePaid(RegularityKind.PROGRAM, ENROLLMENT_ID)).thenReturn(false);

        assertThat(messages()).containsExactly("Falta pagar la matrícula");
    }

    @Test
    void overdueDebtAsksForThePendingPayments() {
        when(probe.hasOverdueDebt(STUDENT_ID)).thenReturn(true);

        assertThat(messages()).containsExactly("Tenés pagos pendientes");
    }

    @Test
    void paidEnrollmentFeeWithoutDebtIsEligible() {
        when(probe.isEnrollmentFeePaid(RegularityKind.PROGRAM, ENROLLMENT_ID)).thenReturn(true);

        assertThat(messages()).isEmpty();
    }

    @Test
    void overdueDebtWithAnApprovedValidExceptionIsEligible() {
        when(probe.hasOverdueDebt(STUDENT_ID)).thenReturn(true);
        when(exceptionConsumer.findUsableProgramExceptionId(STUDENT_ID, ENROLLMENT_ID)).thenReturn(Optional.of(31L));

        assertThat(messages()).isEmpty();
    }

    private List<String> messages() {
        return eligibility.eligibilityOf(STUDENT_ID, null, null).reasons().stream().map(ProcedureIneligibilityReason::message).toList();
    }
}
