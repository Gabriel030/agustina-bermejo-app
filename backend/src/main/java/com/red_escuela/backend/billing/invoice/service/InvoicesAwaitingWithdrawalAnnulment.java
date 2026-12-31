package com.red_escuela.backend.billing.invoice.service;

import com.red_escuela.backend.billing.invoice.domain.Invoice;

import java.util.Collection;
import java.util.Set;

public interface InvoicesAwaitingWithdrawalAnnulment {

    Set<Long> findInvoiceIdsAwaitingWithdrawalAnnulment(Collection<Invoice> invoices);
}
