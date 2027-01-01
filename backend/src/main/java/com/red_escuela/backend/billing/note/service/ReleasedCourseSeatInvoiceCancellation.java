package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.enrollment.api.CourseSeatHoldInvoiceCancellationPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;

@Service
public class ReleasedCourseSeatInvoiceCancellation implements CourseSeatHoldInvoiceCancellationPort {

    private final SystemAdmissionInvoiceCancellation invoiceCancellation;

    public ReleasedCourseSeatInvoiceCancellation(SystemAdmissionInvoiceCancellation invoiceCancellation) {
        this.invoiceCancellation = invoiceCancellation;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void cancelUnpaidInvoicesOfReleasedSeat(Collection<Long> invoiceIds) {
        invoiceIds.stream().distinct().sorted().forEach(invoiceCancellation::cancelWhenUnpaid);
    }
}
