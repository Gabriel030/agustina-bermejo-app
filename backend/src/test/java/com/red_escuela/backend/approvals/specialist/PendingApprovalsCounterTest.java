package com.red_escuela.backend.approvals.specialist;

import com.red_escuela.backend.academicstructure.api.PendingOfferingCycleCounter;
import com.red_escuela.backend.approvals.dto.PendingApprovalsCountResponse;
import com.red_escuela.backend.billing.api.PendingAuthorizationRequestCounter;
import com.red_escuela.backend.enrollment.api.PendingDirectorApprovalRequestCounter;
import com.red_escuela.backend.evaluation.api.PendingEvaluationApprovalCounter;
import com.red_escuela.backend.graduation.api.PendingGraduationRequestCounter;
import com.red_escuela.backend.platform.api.BillingModeGate;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PendingApprovalsCounterTest {

    private final PermissionGate permissionGate = mock(PermissionGate.class);
    private final BillingModeGate billingModeGate = mock(BillingModeGate.class);
    private final PendingGraduationRequestCounter graduationCounter = mock(PendingGraduationRequestCounter.class);
    private final PendingOfferingCycleCounter offeringCounter = mock(PendingOfferingCycleCounter.class);
    private final PendingEvaluationApprovalCounter evaluationCounter = mock(PendingEvaluationApprovalCounter.class);
    private final PendingDirectorApprovalRequestCounter exceptionCounter = mock(PendingDirectorApprovalRequestCounter.class);
    private final PendingAuthorizationRequestCounter authorizationCounter = mock(PendingAuthorizationRequestCounter.class);

    private final PendingApprovalsCounter counter = new PendingApprovalsCounter(permissionGate, billingModeGate,
            graduationCounter, offeringCounter, evaluationCounter, exceptionCounter, authorizationCounter);

    @BeforeEach
    void authenticateCaller() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("1", "n/a", "ROLE_DIRECTOR"));
        when(permissionGate.allows(any(), any())).thenReturn(true);
        when(billingModeGate.allows(BillingMode.MIRROR)).thenReturn(true);
        when(graduationCounter.countAwaitingDirectorApproval()).thenReturn(1L);
        when(offeringCounter.countAwaitingApproval()).thenReturn(2L);
        when(evaluationCounter.countConfigurationsAwaitingApproval()).thenReturn(4L);
        when(exceptionCounter.countRequested()).thenReturn(8L);
        when(evaluationCounter.countGradesAwaitingPublication()).thenReturn(16L);
        when(authorizationCounter.countPendingVisibleToCurrentCaller()).thenReturn(32L);
    }

    @AfterEach
    void clearCaller() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void sumsEachPendingTypeIntoTheTotalAndKeepsTheBreakdown() {
        PendingApprovalsCountResponse response = counter.countForCurrentCaller();

        assertThat(response).isEqualTo(new PendingApprovalsCountResponse(63, 1, 2, 4, 8, 16, 32));
    }

    @Test
    void countsGraduationRequestsOnlyWhenCallerCanReadThem() {
        denyPermission(PendingApprovalsCounter.READ_GRADUATION_REQUESTS);

        PendingApprovalsCountResponse response = counter.countForCurrentCaller();

        assertThat(response.graduations()).isZero();
        assertThat(response.total()).isEqualTo(62);
        verify(graduationCounter, never()).countAwaitingDirectorApproval();
    }

    @Test
    void countsOfferingCyclesWithoutAnyPermissionBecauseTheirListingOnlyRequiresAuthentication() {
        denyEveryPermission();

        assertThat(counter.countForCurrentCaller().offerings()).isEqualTo(2);
    }

    @Test
    void countsEvaluationConfigurationsOnlyWhenCallerCanReadEvaluationSettings() {
        denyPermission(PendingApprovalsCounter.READ_EVALUATION_SETTINGS);

        PendingApprovalsCountResponse response = counter.countForCurrentCaller();

        assertThat(response.evaluationConfigs()).isZero();
        assertThat(response.total()).isEqualTo(59);
        verify(evaluationCounter, never()).countConfigurationsAwaitingApproval();
    }

    @Test
    void countsDirectorExceptionsOnlyWhenCallerCanReadDirectorApprovalRequests() {
        denyPermission(PendingApprovalsCounter.READ_DIRECTOR_APPROVAL_REQUESTS);

        PendingApprovalsCountResponse response = counter.countForCurrentCaller();

        assertThat(response.exceptions()).isZero();
        assertThat(response.total()).isEqualTo(55);
        verify(exceptionCounter, never()).countRequested();
    }

    @Test
    void countsGradesAwaitingPublicationOnlyWhenCallerCanAuthorizeGradePublication() {
        denyPermission(PendingApprovalsCounter.AUTHORIZE_GRADE_PUBLICATION);

        PendingApprovalsCountResponse response = counter.countForCurrentCaller();

        assertThat(response.gradePublications()).isZero();
        assertThat(response.total()).isEqualTo(47);
        verify(evaluationCounter, never()).countGradesAwaitingPublication();
    }

    @Test
    void countsBillingAuthorizationsOnlyWhenCallerCanReadAuthorizationRequests() {
        denyPermission(PendingApprovalsCounter.READ_AUTHORIZATION_REQUESTS);

        PendingApprovalsCountResponse response = counter.countForCurrentCaller();

        assertThat(response.billingAuthorizations()).isZero();
        assertThat(response.total()).isEqualTo(31);
        verify(authorizationCounter, never()).countPendingVisibleToCurrentCaller();
    }

    @Test
    void leavesBillingAuthorizationsAtZeroWhileBillingModuleIsOff() {
        when(billingModeGate.allows(BillingMode.MIRROR)).thenReturn(false);

        PendingApprovalsCountResponse response = counter.countForCurrentCaller();

        assertThat(response.billingAuthorizations()).isZero();
        assertThat(response.total()).isEqualTo(31);
        verify(authorizationCounter, never()).countPendingVisibleToCurrentCaller();
    }

    @Test
    void returnsZeroEverywhereExceptOfferingsWhenCallerHasNoPermission() {
        denyEveryPermission();

        assertThat(counter.countForCurrentCaller()).isEqualTo(new PendingApprovalsCountResponse(2, 0, 2, 0, 0, 0, 0));
    }

    private void denyPermission(String permission) {
        when(permissionGate.allows(any(), eq(permission))).thenReturn(false);
    }

    private void denyEveryPermission() {
        when(permissionGate.allows(any(), any())).thenReturn(false);
    }
}
