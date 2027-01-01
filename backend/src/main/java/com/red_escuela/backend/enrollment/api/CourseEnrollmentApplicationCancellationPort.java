package com.red_escuela.backend.enrollment.api;

import java.util.List;

public interface CourseEnrollmentApplicationCancellationPort {

    List<Long> findInvoiceIdsOfPendingApplicationOfInvoice(Long invoiceId);

    boolean cancelPendingApplicationOfInvoice(Long invoiceId);
}
