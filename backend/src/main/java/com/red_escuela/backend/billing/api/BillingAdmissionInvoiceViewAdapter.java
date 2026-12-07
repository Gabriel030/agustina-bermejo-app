package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.enrollment.api.AdmissionInvoiceView;
import com.red_escuela.backend.enrollment.api.AdmissionInvoiceViewPort;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BillingAdmissionInvoiceViewAdapter implements AdmissionInvoiceViewPort {

    private final InvoiceRepository invoiceRepository;

    public BillingAdmissionInvoiceViewAdapter(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, AdmissionInvoiceView> findViewsByInvoiceIds(Collection<Long> invoiceIds) {
        Map<Long, AdmissionInvoiceView> viewByInvoiceId = new HashMap<>();
        if (invoiceIds.isEmpty()) {
            return viewByInvoiceId;
        }
        invoiceRepository.findByIdIn(invoiceIds).forEach(invoice -> viewByInvoiceId.put(invoice.getId(), viewOf(invoice)));
        return viewByInvoiceId;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean anyInvoiceUnpaid(Collection<Long> invoiceIds) {
        if (invoiceIds.isEmpty()) {
            return false;
        }
        return invoiceRepository.findByIdIn(invoiceIds).stream()
                .anyMatch(invoice -> invoice.getPaymentStatus() != null && invoice.getPaymentStatus() != InvoicePaymentStatus.PAID);
    }

    private static AdmissionInvoiceView viewOf(Invoice invoice) {
        return new AdmissionInvoiceView(invoice.getId(), invoice.getAmounts().total().value(), invoice.getDueDate(),
                invoice.getPaymentStatus() == null ? null : invoice.getPaymentStatus().name());
    }
}
