package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.billing.collections.domain.EnrollmentKind;
import com.red_escuela.backend.billing.collections.exception.EnrollmentPaymentStandingNotFoundException;
import com.red_escuela.backend.enrollment.api.EnrollmentPreceptorScopeChecker;
import com.red_escuela.backend.identity.api.PreceptorScopeFinder;
import com.red_escuela.backend.shared.module.PreceptorAmountsVisibilityPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class PreceptorEnrollmentScopeGuard {

    private final PreceptorAmountsVisibilityPolicy preceptorPolicy;
    private final PreceptorScopeFinder preceptorScopeFinder;
    private final EnrollmentPreceptorScopeChecker scopeChecker;

    public PreceptorEnrollmentScopeGuard(PreceptorAmountsVisibilityPolicy preceptorPolicy, PreceptorScopeFinder preceptorScopeFinder,
                                         EnrollmentPreceptorScopeChecker scopeChecker) {
        this.preceptorPolicy = preceptorPolicy;
        this.preceptorScopeFinder = preceptorScopeFinder;
        this.scopeChecker = scopeChecker;
    }

    public void requireEnrollmentInScopeOfCurrentUser(EnrollmentKind kind, Long enrollmentId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!preceptorPolicy.isScopedPreceptor(authentication)) {
            return;
        }
        Long personId = Long.valueOf(authentication.getName());
        boolean inScope = kind == EnrollmentKind.PROGRAM
                ? scopeChecker.isProgramEnrollmentInScope(enrollmentId, preceptorScopeFinder.assignedSubjectSectionIds(personId),
                preceptorScopeFinder.assignedProgramCohortIds(personId))
                : scopeChecker.isCourseEnrollmentInScope(enrollmentId, preceptorScopeFinder.assignedCourseSectionIds(personId));
        if (!inScope) {
            throw new EnrollmentPaymentStandingNotFoundException();
        }
    }
}
