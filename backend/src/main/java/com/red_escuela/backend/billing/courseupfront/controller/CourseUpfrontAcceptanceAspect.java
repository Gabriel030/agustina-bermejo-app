package com.red_escuela.backend.billing.courseupfront.controller;

import com.red_escuela.backend.billing.courseupfront.usecase.CourseUpfrontTermsUseCase;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import java.util.List;

@Aspect
@Component
public class CourseUpfrontAcceptanceAspect {

    private final CourseUpfrontTermsUseCase courseUpfrontTermsUseCase;
    private final CurrentActorFinder currentActorFinder;

    public CourseUpfrontAcceptanceAspect(CourseUpfrontTermsUseCase courseUpfrontTermsUseCase, CurrentActorFinder currentActorFinder) {
        this.courseUpfrontTermsUseCase = courseUpfrontTermsUseCase;
        this.currentActorFinder = currentActorFinder;
    }

    @Before("@annotation(com.red_escuela.backend.billing.courseupfront.controller.RequiresCourseUpfrontAcceptance) && args(invoiceId, ..)")
    public void requireAcceptance(JoinPoint joinPoint, Long invoiceId) {
        courseUpfrontTermsUseCase.requireAcceptedToPay(currentActorFinder.currentStudentId(), List.of(invoiceId));
    }
}
