package com.red_escuela.backend.enrollment.api;

import java.util.Collection;

public interface CourseSeatHoldInvoiceCancellationPort {

    void cancelUnpaidInvoicesOfReleasedSeat(Collection<Long> invoiceIds);

    void releaseChargesOfExpiredSeat(Collection<Long> invoiceIds, String courseName);
}
