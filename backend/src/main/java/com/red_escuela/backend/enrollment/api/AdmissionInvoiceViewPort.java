package com.red_escuela.backend.enrollment.api;

import java.util.Collection;
import java.util.Map;

public interface AdmissionInvoiceViewPort {
    Map<Long, AdmissionInvoiceView> findViewsByInvoiceIds(Collection<Long> invoiceIds);

    boolean anyInvoiceUnpaid(Collection<Long> invoiceIds);
}
