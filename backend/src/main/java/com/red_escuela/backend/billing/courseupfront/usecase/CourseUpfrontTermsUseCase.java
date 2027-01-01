package com.red_escuela.backend.billing.courseupfront.usecase;

import com.red_escuela.backend.billing.courseupfront.dto.AcceptCourseUpfrontTermsRequest;
import com.red_escuela.backend.billing.courseupfront.dto.CourseUpfrontTermsResponse;

import java.util.Collection;

public interface CourseUpfrontTermsUseCase {

    CourseUpfrontTermsResponse termsOfOwnInvoice(Long studentId, Long invoiceId);

    CourseUpfrontTermsResponse acceptTermsOfOwnInvoice(Long studentId, Long personId, Long invoiceId, AcceptCourseUpfrontTermsRequest request);

    void requireAcceptedToPay(Long studentId, Collection<Long> invoiceIds);
}
