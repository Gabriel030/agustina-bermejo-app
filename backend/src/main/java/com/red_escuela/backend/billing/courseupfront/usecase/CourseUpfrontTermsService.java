package com.red_escuela.backend.billing.courseupfront.usecase;

import com.red_escuela.backend.billing.courseupfront.domain.CourseUpfrontTerms;
import com.red_escuela.backend.billing.courseupfront.dto.AcceptCourseUpfrontTermsRequest;
import com.red_escuela.backend.billing.courseupfront.dto.CourseUpfrontTermsResponse;
import com.red_escuela.backend.billing.courseupfront.exception.CourseUpfrontTermsNotAcceptedException;
import com.red_escuela.backend.billing.courseupfront.repository.CourseUpfrontAcceptanceStore;
import com.red_escuela.backend.billing.exception.InvoiceNotFoundException;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

@UseCase
public class CourseUpfrontTermsService implements CourseUpfrontTermsUseCase {

    private final CourseUpfrontAcceptanceStore store;

    public CourseUpfrontTermsService(CourseUpfrontAcceptanceStore store) {
        this.store = store;
    }

    @Override
    @Transactional(readOnly = true)
    public CourseUpfrontTermsResponse termsOfOwnInvoice(Long studentId, Long invoiceId) {
        List<Long> enrollmentIds = upfrontEnrollmentsOfOwnInvoice(studentId, invoiceId);
        return responseOf(enrollmentIds);
    }

    @Override
    @Transactional
    public CourseUpfrontTermsResponse acceptTermsOfOwnInvoice(Long studentId, Long personId, Long invoiceId, AcceptCourseUpfrontTermsRequest request) {
        List<Long> enrollmentIds = upfrontEnrollmentsOfOwnInvoice(studentId, invoiceId);
        if (!request.termsAccepted() || !CourseUpfrontTerms.VERSION.equals(request.termsVersion())) {
            throw new CourseUpfrontTermsNotAcceptedException();
        }
        LocalDateTime now = ApplicationTime.now();
        enrollmentIds.forEach(id -> store.recordAcceptance(id, personId, CourseUpfrontTerms.VERSION, CourseUpfrontTerms.TEXT, now));
        return responseOf(enrollmentIds);
    }

    @Override
    @Transactional(readOnly = true)
    public void requireAcceptedToPay(Long studentId, Collection<Long> invoiceIds) {
        if (invoiceIds == null || invoiceIds.stream().noneMatch(Objects::nonNull)) {
            return;
        }
        boolean pending = store.findUpfrontCourseEnrollmentIds(invoiceIds, studentId).stream()
                .anyMatch(id -> store.findAcceptedAt(id, CourseUpfrontTerms.VERSION).isEmpty());
        if (pending) {
            throw new CourseUpfrontTermsNotAcceptedException();
        }
    }

    private List<Long> upfrontEnrollmentsOfOwnInvoice(Long studentId, Long invoiceId) {
        if (!store.isOwnInvoice(invoiceId, studentId)) {
            throw new InvoiceNotFoundException(invoiceId);
        }
        return store.findUpfrontCourseEnrollmentIds(List.of(invoiceId), studentId);
    }

    private CourseUpfrontTermsResponse responseOf(List<Long> enrollmentIds) {
        LocalDateTime acceptedAt = enrollmentIds.stream().map(id -> store.findAcceptedAt(id, CourseUpfrontTerms.VERSION).orElse(null))
                .filter(Objects::nonNull).findFirst().orElse(null);
        return new CourseUpfrontTermsResponse(!enrollmentIds.isEmpty(), CourseUpfrontTerms.VERSION, CourseUpfrontTerms.TEXT, acceptedAt);
    }
}
