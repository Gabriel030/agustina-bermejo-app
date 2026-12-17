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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.function.LongSupplier;

@Component
public class PendingApprovalsCounter {

    static final String READ_GRADUATION_REQUESTS = "graduation.read_requests";
    static final String READ_EVALUATION_SETTINGS = "evaluation.read_evaluation_settings";
    static final String READ_DIRECTOR_APPROVAL_REQUESTS = "enrollment.read_director_approval_requests";
    static final String AUTHORIZE_GRADE_PUBLICATION = "evaluation.authorize_grade_publication";
    static final String READ_AUTHORIZATION_REQUESTS = "billing.read_authorization_requests";

    private final PermissionGate permissionGate;
    private final BillingModeGate billingModeGate;
    private final PendingGraduationRequestCounter graduationCounter;
    private final PendingOfferingCycleCounter offeringCounter;
    private final PendingEvaluationApprovalCounter evaluationCounter;
    private final PendingDirectorApprovalRequestCounter exceptionCounter;
    private final PendingAuthorizationRequestCounter authorizationCounter;

    public PendingApprovalsCounter(PermissionGate permissionGate, BillingModeGate billingModeGate,
                                   PendingGraduationRequestCounter graduationCounter, PendingOfferingCycleCounter offeringCounter,
                                   PendingEvaluationApprovalCounter evaluationCounter,
                                   PendingDirectorApprovalRequestCounter exceptionCounter,
                                   PendingAuthorizationRequestCounter authorizationCounter) {
        this.permissionGate = permissionGate;
        this.billingModeGate = billingModeGate;
        this.graduationCounter = graduationCounter;
        this.offeringCounter = offeringCounter;
        this.evaluationCounter = evaluationCounter;
        this.exceptionCounter = exceptionCounter;
        this.authorizationCounter = authorizationCounter;
    }

    public PendingApprovalsCountResponse countForCurrentCaller() {
        Authentication caller = SecurityContextHolder.getContext().getAuthentication();
        return PendingApprovalsCountResponse.of(
                countIfAllowed(caller, READ_GRADUATION_REQUESTS, graduationCounter::countAwaitingDirectorApproval),
                offeringCounter.countAwaitingApproval(),
                countIfAllowed(caller, READ_EVALUATION_SETTINGS, evaluationCounter::countConfigurationsAwaitingApproval),
                countIfAllowed(caller, READ_DIRECTOR_APPROVAL_REQUESTS, exceptionCounter::countRequested),
                countIfAllowed(caller, AUTHORIZE_GRADE_PUBLICATION, evaluationCounter::countGradesAwaitingPublication),
                billingModeGate.allows(BillingMode.MIRROR)
                        ? countIfAllowed(caller, READ_AUTHORIZATION_REQUESTS, authorizationCounter::countPendingVisibleToCurrentCaller)
                        : 0);
    }

    private long countIfAllowed(Authentication caller, String permission, LongSupplier counter) {
        return permissionGate.allows(caller, permission) ? counter.getAsLong() : 0;
    }
}
