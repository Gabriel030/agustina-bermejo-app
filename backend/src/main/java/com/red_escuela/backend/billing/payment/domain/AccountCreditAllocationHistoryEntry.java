package com.red_escuela.backend.billing.payment.domain;

import com.red_escuela.backend.billing.account.domain.AllocationWithUndoDate;
import com.red_escuela.backend.billing.account.domain.PaymentAllocation;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceLine;
import com.red_escuela.backend.shared.domain.Money;

import java.time.LocalDate;
import java.util.Optional;

public record AccountCreditAllocationHistoryEntry(Long allocationId, Long invoiceId, String invoiceNumber, String invoiceConcept, Money amount, LocalDate effectiveDate,
                                                  LocalDate allocatedOn, Optional<LocalDate> undoneOn) {

    public static AccountCreditAllocationHistoryEntry of(AllocationWithUndoDate allocationWithUndoDate, Invoice invoice) {
        PaymentAllocation allocation = allocationWithUndoDate.allocation();
        String concept = invoice.getLines().stream().findFirst().map(InvoiceLine::getConcept).orElse("");
        return new AccountCreditAllocationHistoryEntry(allocation.getId(), allocation.getInvoiceId(), invoice.getInvoiceNumber().value(), concept,
                allocation.getAmount().value(), allocation.getEffectiveDate(), allocation.getAllocatedOn(), allocationWithUndoDate.undoneOn());
    }
}
