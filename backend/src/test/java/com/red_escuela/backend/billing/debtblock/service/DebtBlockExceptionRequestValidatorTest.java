package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequestStatus;
import com.red_escuela.backend.billing.authorization.domain.FoundAuthorizationRequest;
import com.red_escuela.backend.billing.authorization.service.AuthorizationRequestFinder;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionAlreadyActiveException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionNotNeededException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionRequestAlreadyPendingException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionTermAlreadyEndedException;
import com.red_escuela.backend.billing.debtblock.operation.GrantDebtBlockExceptionCommand;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("D-559")
class DebtBlockExceptionRequestValidatorTest {

    private static final Long STUDENT_ID = 4L;
    private static final Long TERM_ID = 9L;
    private static final DebtBlockContext CONTEXT = DebtBlockContext.FINAL_EXAM;
    private static final GrantDebtBlockExceptionCommand COMMAND = new GrantDebtBlockExceptionCommand(STUDENT_ID, CONTEXT, TERM_ID, "Plan de pagos", 70L, false);

    private final DebtBlockExceptionManager manager = mock(DebtBlockExceptionManager.class);
    private final AuthorizationRequestFinder requestFinder = mock(AuthorizationRequestFinder.class);
    private final StudentDebtBlockFinder blockFinder = mock(StudentDebtBlockFinder.class);
    private DebtBlockExceptionRequestValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DebtBlockExceptionRequestValidator(manager, requestFinder, blockFinder);
        when(blockFinder.isStudentBlockedIn(STUDENT_ID, CONTEXT)).thenReturn(true);
        when(requestFinder.findNewestFirstByPayloadFields(any(), any())).thenReturn(List.of());
    }

    private void requestsInState(AuthorizationRequestStatus status) {
        FoundAuthorizationRequest found = new FoundAuthorizationRequest(1L, status, Instant.parse("2027-05-09T10:00:00Z"), null, null);
        when(requestFinder.findNewestFirstByPayloadFields(eq(BillingOperationType.GRANT_DEBT_BLOCK_EXCEPTION),
                eq(Map.of("studentId", STUDENT_ID, "context", "FINAL_EXAM", "termId", TERM_ID)))).thenReturn(List.of(found));
    }

    @Test
    void blockedStudentWithoutPendingRequestMayRequest() {
        assertThatCode(() -> validator.requireRequestable(COMMAND)).doesNotThrowAnyException();
    }

    @Test
    void studentWhoIsNotBlockedHasNothingToRequest() {
        when(blockFinder.isStudentBlockedIn(STUDENT_ID, CONTEXT)).thenReturn(false);

        assertThatThrownBy(() -> validator.requireRequestable(COMMAND)).isInstanceOf(DebtBlockExceptionNotNeededException.class);
    }

    @Test
    void pendingRequestForTheSameTermBlocksANewOne() {
        requestsInState(AuthorizationRequestStatus.PENDING);

        assertThatThrownBy(() -> validator.requireRequestable(COMMAND)).isInstanceOf(DebtBlockExceptionRequestAlreadyPendingException.class);
    }

    @Test
    void rejectedRequestDoesNotBlockANewOne() {
        requestsInState(AuthorizationRequestStatus.REJECTED);

        assertThatCode(() -> validator.requireRequestable(COMMAND)).doesNotThrowAnyException();
    }

    @Test
    void endedTermIsReportedBeforeAnythingElse() {
        doThrow(new DebtBlockExceptionTermAlreadyEndedException(TERM_ID)).when(manager).requireGrantable(COMMAND);
        when(blockFinder.isStudentBlockedIn(STUDENT_ID, CONTEXT)).thenReturn(false);

        assertThatThrownBy(() -> validator.requireRequestable(COMMAND)).isInstanceOf(DebtBlockExceptionTermAlreadyEndedException.class);
    }

    @Test
    void activeExceptionIsReportedBeforeNotBeingBlocked() {
        doThrow(new DebtBlockExceptionAlreadyActiveException(STUDENT_ID)).when(manager).requireGrantable(COMMAND);
        when(blockFinder.isStudentBlockedIn(STUDENT_ID, CONTEXT)).thenReturn(false);

        assertThatThrownBy(() -> validator.requireRequestable(COMMAND)).isInstanceOf(DebtBlockExceptionAlreadyActiveException.class);
    }
}
