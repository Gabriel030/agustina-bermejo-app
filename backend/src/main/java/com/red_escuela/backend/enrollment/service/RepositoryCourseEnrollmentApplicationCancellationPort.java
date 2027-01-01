package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.api.CourseEnrollmentApplicationCancellationPort;
import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class RepositoryCourseEnrollmentApplicationCancellationPort implements CourseEnrollmentApplicationCancellationPort {
    private final CourseEnrollmentApplicationRepository applicationRepository;

    public RepositoryCourseEnrollmentApplicationCancellationPort(CourseEnrollmentApplicationRepository applicationRepository) {
        this.applicationRepository = applicationRepository;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Long> findInvoiceIdsOfPendingApplicationOfInvoice(Long invoiceId) {
        return applicationRepository.findLockedPendingByInvoiceId(invoiceId).stream()
                .flatMap(application -> application.coveredInvoiceIds().stream())
                .distinct()
                .toList();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean cancelPendingApplicationOfInvoice(Long invoiceId) {
        boolean cancelled = false;
        for (CourseEnrollmentApplication application : applicationRepository.findLockedPendingByInvoiceId(invoiceId)) {
            cancelled |= application.cancelIfPending();
        }
        return cancelled;
    }
}
