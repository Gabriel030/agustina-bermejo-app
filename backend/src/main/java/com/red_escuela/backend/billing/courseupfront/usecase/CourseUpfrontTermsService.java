package com.red_escuela.backend.billing.courseupfront.usecase;

import com.red_escuela.backend.billing.courseupfront.dto.AcceptCourseUpfrontTermsRequest;
import com.red_escuela.backend.billing.courseupfront.dto.CourseUpfrontTermsResponse;
import com.red_escuela.backend.billing.courseupfront.service.CourseUpfrontAcceptanceGate;
import com.red_escuela.backend.shared.UseCase;

import java.util.Collection;

@UseCase
public class CourseUpfrontTermsService implements CourseUpfrontTermsUseCase {

    private final CourseUpfrontAcceptanceGate gate;

    public CourseUpfrontTermsService(CourseUpfrontAcceptanceGate gate) {
        this.gate = gate;
    }

    @Override
    public CourseUpfrontTermsResponse termsOfOwnInvoice(Long studentId, Long invoiceId) {
        return gate.termsOfOwnInvoice(studentId, invoiceId);
    }

    @Override
    public CourseUpfrontTermsResponse acceptTermsOfOwnInvoice(Long studentId, Long personId, Long invoiceId, AcceptCourseUpfrontTermsRequest request) {
        return gate.acceptTermsOfOwnInvoice(studentId, personId, invoiceId, request);
    }

    @Override
    public void requireAcceptedToPay(Long studentId, Collection<Long> invoiceIds) {
        gate.requireAcceptedToPay(studentId, invoiceIds);
    }
}
