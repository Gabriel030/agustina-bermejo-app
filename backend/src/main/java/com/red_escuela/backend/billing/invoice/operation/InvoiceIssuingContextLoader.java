package com.red_escuela.backend.billing.invoice.operation;

import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingContext;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;

import java.time.LocalDate;

public interface InvoiceIssuingContextLoader {

    InvoiceIssuingContext loadContextLockingRecipient(InvoiceIssuingRequest request);

    InvoiceIssuingContext loadContextWithoutLocks(InvoiceIssuingRequest request, LocalDate issueDate);
}
