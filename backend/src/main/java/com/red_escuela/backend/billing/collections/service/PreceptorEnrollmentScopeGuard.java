package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.billing.collections.domain.EnrollmentKind;
import com.red_escuela.backend.billing.collections.exception.EnrollmentPaymentStandingNotFoundException;
import com.red_escuela.backend.enrollment.api.EnrollmentPreceptorScopeChecker;
import com.red_escuela.backend.shared.scope.DataScope;
import com.red_escuela.backend.shared.scope.DataScopeResolver;
import org.springframework.stereotype.Component;

@Component
public class PreceptorEnrollmentScopeGuard {

    public static final String READ_ALL_PAYMENT_STANDING_PERMISSION = "billing.read_payment_standing_all";

    private final DataScopeResolver dataScopeResolver;
    private final EnrollmentPreceptorScopeChecker scopeChecker;

    public PreceptorEnrollmentScopeGuard(DataScopeResolver dataScopeResolver, EnrollmentPreceptorScopeChecker scopeChecker) {
        this.dataScopeResolver = dataScopeResolver;
        this.scopeChecker = scopeChecker;
    }

    public void requireEnrollmentInScopeOfCurrentUser(EnrollmentKind kind, Long enrollmentId) {
        DataScope scope = dataScopeResolver.resolveForCurrentUser(READ_ALL_PAYMENT_STANDING_PERMISSION);
        if (scope.unrestricted()) {
            return;
        }
        boolean inScope = kind == EnrollmentKind.PROGRAM
                ? scopeChecker.isProgramEnrollmentInScope(enrollmentId, scope.subjectSectionIds(), scope.programCohortIds())
                : scopeChecker.isCourseEnrollmentInScope(enrollmentId, scope.courseSectionIds());
        if (!inScope) {
            throw new EnrollmentPaymentStandingNotFoundException();
        }
    }
}
