package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.collections.service.ExamFeeOverdueDebtGuard;
import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.billing.configuration.domain.ExamRightRule;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingService;
import com.red_escuela.backend.billing.note.service.CancelInvoiceOperation;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.pricing.service.PriceReader;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.ProgramProgressReader;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.ExamRightContext;
import com.red_escuela.backend.shared.module.ExamRightStatus;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BillingExamRightAdapterTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 3, 3);

    private final BillingConfigurationReader configurationReader = mock(BillingConfigurationReader.class);
    private final CurrentBillingModePort billingMode = mock(CurrentBillingModePort.class);
    private final ProgramProgressReader programProgressReader = mock(ProgramProgressReader.class);
    private final BillingExamRightAdapter adapter = new BillingExamRightAdapter(configurationReader, billingMode,
            mock(ProgramEnrollmentFinder.class, org.mockito.Answers.RETURNS_DEEP_STUBS), programProgressReader, mock(PriceReader.class),
            mock(StudentOverdueDebtFinder.class), mock(ExamFeeOverdueDebtGuard.class), mock(InvoiceRepository.class),
            mock(InvoiceIssuingService.class), mock(BillingOperationPipeline.class), mock(CancelInvoiceOperation.class),
            mock(org.springframework.context.ApplicationEventPublisher.class),
            Clock.fixed(Instant.parse("2027-03-03T12:00:00Z"), ZoneOffset.UTC));

    private final ExamRightContext context = new ExamRightContext(1L, 2L, 3L, TODAY.minusMonths(1));

    private void rule(BillingMode mode, boolean enabled, int freeMonths) {
        when(billingMode.currentMode()).thenReturn(mode);
        when(configurationReader.findExamRightRuleEffectiveOn(any())).thenReturn(Optional.of(new ExamRightRule(enabled, freeMonths)));
    }

    @Test
    @Tag("D-037")
    void theFreePeriodDoesNotApplyToWhoNoLongerPaysTuition() {
        rule(BillingMode.FULL, true, 12);
        when(programProgressReader.hasOnlyFinalExamsLeft(anyLong())).thenReturn(true);

        assertThat(adapter.quote(context).status()).isEqualTo(ExamRightStatus.NO_LONGER_PAYS_TUITION);
    }

    @Test
    void nothingIsChargedWhenTheRuleIsOffOrBillingIsNotFull() {
        rule(BillingMode.FULL, false, 0);
        assertThat(adapter.quote(context).status()).isEqualTo(ExamRightStatus.NOT_APPLICABLE);

        rule(BillingMode.MIRROR, true, 0);
        assertThat(adapter.quote(context).status()).isEqualTo(ExamRightStatus.NOT_APPLICABLE);
    }
}
