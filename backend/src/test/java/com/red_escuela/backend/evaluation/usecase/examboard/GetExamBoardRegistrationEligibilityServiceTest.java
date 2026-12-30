package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.shared.module.ExamRightQuote;
import org.junit.jupiter.api.BeforeEach;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationBlockReason;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationEligibilityResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardRegistrationManager;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.DebtBlockDecision;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetExamBoardRegistrationEligibilityServiceTest {

    private final ExamBoardRegistrationManager manager = mock(ExamBoardRegistrationManager.class);
    private final GetExamBoardRegistrationEligibilityService service = new GetExamBoardRegistrationEligibilityService(manager);

    @BeforeEach
    void quoteNothing() {
        when(manager.quoteExamRight(7L, 9L)).thenReturn(ExamRightQuote.notApplicable());
    }

    @Test
    void blockedDecisionBecomesDebtReasonWithTheFigures() {
        Money amount = Money.of(new BigDecimal("120.00"), Currency.ARS);
        when(manager.decideDebtBlockOfStudent(7L, 5L, 9L)).thenReturn(DebtBlockDecision.of(false, 1, amount, false));

        ExamBoardRegistrationEligibilityResponse response = service.get(new GetExamBoardRegistrationEligibilityCommand(7L, 5L, 9L));

        assertThat(response.eligible()).isFalse();
        assertThat(response.blockReason()).isEqualTo(ExamBoardRegistrationBlockReason.DEBT);
        assertThat(response.overdueDocuments()).isEqualTo(1);
        assertThat(response.overdueAmount()).isEqualTo(amount);
    }

    @Test
    void allowedDecisionWithDebtWithinTheCapHidesTheFigures() {
        when(manager.decideDebtBlockOfStudent(7L, 5L, 9L)).thenReturn(DebtBlockDecision.of(true, 1, Money.of(new BigDecimal("120.00"), Currency.ARS), true));

        ExamBoardRegistrationEligibilityResponse response = service.get(new GetExamBoardRegistrationEligibilityCommand(7L, 5L, 9L));

        assertThat(response.eligible()).isTrue();
        assertThat(response.blockReason()).isNull();
        assertThat(response.overdueDocuments()).isZero();
        assertThat(response.overdueAmount()).isNull();
        assertThat(response.paymentUnderReview()).isFalse();
    }
}
