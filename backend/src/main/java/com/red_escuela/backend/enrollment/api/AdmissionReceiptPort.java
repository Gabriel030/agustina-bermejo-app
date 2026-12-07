package com.red_escuela.backend.enrollment.api;

import java.util.Collection;
import java.util.Map;

public interface AdmissionReceiptPort {
    Map<Long, AdmissionReceiptView> findLatestReceiptByInvoiceIds(Collection<Long> invoiceIds);
}
