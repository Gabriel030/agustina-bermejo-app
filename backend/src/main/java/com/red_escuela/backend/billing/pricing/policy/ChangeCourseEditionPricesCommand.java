package com.red_escuela.backend.billing.pricing.policy;

import com.red_escuela.backend.billing.operation.DirectorApprovable;
import com.red_escuela.backend.billing.operation.ResumedFromAuthorizationRequest;
import java.time.LocalDate;
import java.util.List;

public record ChangeCourseEditionPricesCommand(Long courseId, List<CourseEditionPriceItem> items, String changeReason, LocalDate effectiveFrom,
                                               LocalDate decisionDeadline, Long requestedByPersonId, boolean requestedByDirector,
                                               Long authorizationRequestId)
        implements DirectorApprovable, ResumedFromAuthorizationRequest<ChangeCourseEditionPricesCommand> {

    @Override
    public ChangeCourseEditionPricesCommand resumedFromAuthorizationRequest(Long authorizationRequestId) {
        return new ChangeCourseEditionPricesCommand(courseId, items, changeReason, effectiveFrom, decisionDeadline, requestedByPersonId,
                requestedByDirector, authorizationRequestId);
    }

    @Override
    public String authorizationReason() {
        return "Cambio de precio de " + items.size() + " comisiones del curso (id " + courseId + "): " + changeReason;
    }

    @Override
    public LocalDate authorizationExpiresOn() {
        return decisionDeadline;
    }
}
